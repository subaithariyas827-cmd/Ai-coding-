package com.example.runner

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebSettings
import android.webkit.WebView
import com.example.data.model.RunMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.json.JSONTokener

data class ExecutionResult(
    val stdout: String,
    val stderr: String,
    val returnValue: String?,
    val durationMs: Long,
    val exitCode: Int,
    val runMode: RunMode,
    val summaryNote: String? = null,
    val quickFixCode: String? = null,
) {
    val isSuccess: Boolean get() = exitCode == 0
}

class JsLocalRunner(private val appContext: Context) {

    private var webView: WebView? = null

    @SuppressLint("SetJavaScriptEnabled")
    private fun ensureWebView(): WebView {
        return webView ?: WebView(appContext).apply {
            settings.javaScriptEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.cacheMode = WebSettings.LOAD_NO_CACHE
            webView = this
        }
    }

    private fun resetWebView() {
        webView?.let {
            it.stopLoading()
            it.destroy()
        }
        webView = null
    }

    suspend fun execute(code: String, stdin: String): ExecutionResult = withContext(Dispatchers.Main) {
        val startMs = System.currentTimeMillis()
        val deferred = CompletableDeferred<String>()

        try {
            val view = ensureWebView()
            val encodedCode = JSONObject.quote(code)
            val encodedStdin = JSONObject.quote(stdin)

            val harness = """
                (function() {
                  const __logs = [];
                  const __errs = [];
                  const __stdinLines = ($encodedStdin).split('\n');
                  let __stdinIndex = 0;
                  const __format = (args) => Array.from(args).map(a => {
                    if (a === null) return 'null';
                    if (a === undefined) return 'undefined';
                    if (typeof a === 'object') {
                      try { return JSON.stringify(a); } catch (e) { return String(a); }
                    }
                    return String(a);
                  }).join(' ');
                  const console = {
                    log: (...args) => __logs.push(__format(args)),
                    info: (...args) => __logs.push(__format(args)),
                    warn: (...args) => __logs.push('[warn] ' + __format(args)),
                    error: (...args) => __errs.push(__format(args)),
                  };
                  const prompt = (msg) => {
                    if (msg) __logs.push(String(msg));
                    return __stdinIndex < __stdinLines.length ? __stdinLines[__stdinIndex++] : '';
                  };
                  const readline = () => prompt('');
                  try {
                    const __fn = new Function('console', 'prompt', 'readline', $encodedCode);
                    const __ret = __fn(console, prompt, readline);
                    return JSON.stringify({
                      ok: true,
                      stdout: __logs.join('\n'),
                      stderr: __errs.join('\n'),
                      ret: __ret === undefined ? null : (typeof __ret === 'object' ? JSON.stringify(__ret) : String(__ret))
                    });
                  } catch (e) {
                    return JSON.stringify({
                      ok: false,
                      stdout: __logs.join('\n'),
                      stderr: (__errs.length ? __errs.join('\n') + '\n' : '') + (e && e.stack ? e.stack : String(e)),
                      ret: null
                    });
                  }
                })();
            """.trimIndent()

            view.evaluateJavascript(harness) { raw ->
                if (!deferred.isCompleted) {
                    deferred.complete(raw ?: "null")
                }
            }

            val rawJson = withTimeout(5_000L) { deferred.await() }
            val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)

            val parsedValue = JSONTokener(rawJson).nextValue()
            val jsonString = parsedValue as? String ?: rawJson
            val obj = JSONObject(jsonString)

            val ok = obj.optBoolean("ok", false)
            val stdout = obj.optString("stdout", "")
            val stderr = obj.optString("stderr", "")
            val ret = if (obj.isNull("ret")) null else obj.optString("ret")

            ExecutionResult(
                stdout = stdout,
                stderr = stderr,
                returnValue = ret,
                durationMs = elapsed,
                exitCode = if (ok && stderr.isBlank()) 0 else if (ok) 0 else 1,
                runMode = RunMode.DEVICE_JS,
                summaryNote = "Executed locally in Android WebView JS engine in ${elapsed}ms"
            )
        } catch (_: TimeoutCancellationException) {
            resetWebView()
            ExecutionResult(
                stdout = "",
                stderr = "Execution timed out after 5,000ms (possible infinite loop).",
                returnValue = null,
                durationMs = 5_000L,
                exitCode = 124,
                runMode = RunMode.DEVICE_JS,
                summaryNote = "Engine reset after timeout"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ExecutionResult(
                stdout = "",
                stderr = "Local JS Engine error: ${e.localizedMessage ?: e.javaClass.simpleName}",
                returnValue = null,
                durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L),
                exitCode = 1,
                runMode = RunMode.DEVICE_JS,
                summaryNote = "Try running with AI Sandbox"
            )
        }
    }

    fun destroy() {
        resetWebView()
    }
}
