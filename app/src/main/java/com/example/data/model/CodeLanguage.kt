package com.example.data.model

enum class CodeLanguage(
    val id: String,
    val displayName: String,
    val extension: String,
    val runtimeBadge: String,
    val supportsLocalJs: Boolean,
    val starterCode: String,
) {
    JAVASCRIPT(
        id = "javascript",
        displayName = "JavaScript",
        extension = "js",
        runtimeBadge = "On-Device JS",
        supportsLocalJs = true,
        starterCode = """
            // Runs instantly in the on-device JS engine
            function fibonacci(n) {
              const seq = [0, 1];
              for (let i = 2; i < n; i++) {
                seq.push(seq[i - 1] + seq[i - 2]);
              }
              return seq.slice(0, n);
            }

            const result = fibonacci(10);
            console.log("Fibonacci(10):", result.join(", "));
            console.log("Sum:", result.reduce((a, b) => a + b, 0));
        """.trimIndent()
    ),
    PYTHON(
        id = "python",
        displayName = "Python",
        extension = "py",
        runtimeBadge = "AI Sandbox",
        supportsLocalJs = false,
        starterCode = """
            # Runs via Gemini AI Sandbox with trace & diagnostics
            def is_prime(n: int) -> bool:
                if n < 2:
                    return False
                return all(n % i != 0 for i in range(2, int(n ** 0.5) + 1))

            primes = [n for n in range(2, 40) if is_prime(n)]
            print(f"Found {len(primes)} primes under 40:")
            print(primes)
        """.trimIndent()
    ),
    KOTLIN(
        id = "kotlin",
        displayName = "Kotlin",
        extension = "kt",
        runtimeBadge = "AI Sandbox",
        supportsLocalJs = false,
        starterCode = """
            data class Task(val title: String, val minutes: Int)

            fun main() {
                val sprint = listOf(
                    Task("Parse AST", 12),
                    Task("Run Sandbox", 5),
                    Task("AI Explain", 8)
                )
                val total = sprint.sumOf { it.minutes }
                println("Sprint tasks: ${'$'}{sprint.size}, total time: ${'$'}{total}m")
                sprint.forEach { println(" - ${'$'}{it.title} (${'$'}{it.minutes}m)") }
            }
        """.trimIndent()
    ),
    CPP(
        id = "cpp",
        displayName = "C++",
        extension = "cpp",
        runtimeBadge = "AI Sandbox",
        supportsLocalJs = false,
        starterCode = """
            #include <iostream>
            #include <vector>
            #include <numeric>

            int main() {
                std::vector<int> nums = {4, 8, 15, 16, 23, 42};
                int sum = std::accumulate(nums.begin(), nums.end(), 0);
                std::cout << "Count: " << nums.size() << "\n";
                std::cout << "Sum: " << sum << "\n";
                return 0;
            }
        """.trimIndent()
    ),
    JAVA(
        id = "java",
        displayName = "Java",
        extension = "java",
        runtimeBadge = "AI Sandbox",
        supportsLocalJs = false,
        starterCode = """
            import java.util.List;

            public class Main {
                public static void main(String[] args) {
                    List<String> langs = List.of("Java", "Kotlin", "Python");
                    langs.stream()
                         .map(String::toUpperCase)
                         .forEach(System.out::println);
                }
            }
        """.trimIndent()
    ),
    TYPESCRIPT(
        id = "typescript",
        displayName = "TypeScript",
        extension = "ts",
        runtimeBadge = "AI Sandbox",
        supportsLocalJs = false,
        starterCode = """
            interface Metric {
              label: string;
              ms: number;
            }

            const metrics: Metric[] = [
              { label: "Lex", ms: 3 },
              { label: "Eval", ms: 14 }
            ];

            const total = metrics.reduce((acc, m) => acc + m.ms, 0);
            console.log(`Total runtime: ${'$'}{total}ms`);
        """.trimIndent()
    ),
    SQL(
        id = "sql",
        displayName = "SQL",
        extension = "sql",
        runtimeBadge = "AI Sandbox",
        supportsLocalJs = false,
        starterCode = """
            WITH scores AS (
              SELECT 'Ada' AS dev, 98 AS points UNION ALL
              SELECT 'Linus', 94 UNION ALL
              SELECT 'Grace', 99
            )
            SELECT dev, points
            FROM scores
            ORDER BY points DESC;
        """.trimIndent()
    ),
    BASH(
        id = "bash",
        displayName = "Bash",
        extension = "sh",
        runtimeBadge = "AI Sandbox",
        supportsLocalJs = false,
        starterCode = """
            #!/usr/bin/env bash
            for i in 1 2 3 4; do
              echo "Step #${'$'}i ready"
            done
        """.trimIndent()
    );

    companion object {
        fun safeFromId(raw: String?): CodeLanguage =
            entries.firstOrNull { it.id == raw } ?: JAVASCRIPT
    }
}

data class StarterTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val language: CodeLanguage,
    val code: String,
)

val BuiltInTemplates = listOf(
    StarterTemplate(
        id = "js_fib",
        title = "Fibonacci Sequence",
        subtitle = "Instant on-device JS execution",
        language = CodeLanguage.JAVASCRIPT,
        code = CodeLanguage.JAVASCRIPT.starterCode
    ),
    StarterTemplate(
        id = "py_primes",
        title = "Prime Sieve",
        subtitle = "Python comprehension & math",
        language = CodeLanguage.PYTHON,
        code = CodeLanguage.PYTHON.starterCode
    ),
    StarterTemplate(
        id = "js_buggy",
        title = "Debug Challenge (JS)",
        subtitle = "Try running & tap AI Fix!",
        language = CodeLanguage.JAVASCRIPT,
        code = """
            // Intentional bug: off-by-one + undefined method
            function averageScore(scores) {
              let total = 0;
              for (let i = 0; i <= scores.length; i++) {
                total += scores[i].value;
              }
              return total / scores.length;
            }

            console.log(averageScore([{ value: 10 }, { value: 20 }]));
        """.trimIndent()
    ),
    StarterTemplate(
        id = "kt_sprint",
        title = "Kotlin Data Pipeline",
        subtitle = "Collections & sumOf",
        language = CodeLanguage.KOTLIN,
        code = CodeLanguage.KOTLIN.starterCode
    ),
    StarterTemplate(
        id = "sql_rank",
        title = "SQL Leaderboard CTE",
        subtitle = "Common table expression query",
        language = CodeLanguage.SQL,
        code = CodeLanguage.SQL.starterCode
    )
)
