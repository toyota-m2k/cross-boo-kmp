package io.github.toyota32k.kmp.util

object ConsoleEncoding {
    fun fix() {
        try {
            System.setOut(java.io.PrintStream(System.out, true, Charsets.UTF_8))
            System.setErr(java.io.PrintStream(System.err, true, Charsets.UTF_8))
        } catch (_: Exception) {}
        println("file.encoding=" + System.getProperty("file.encoding"))
        println("console.encoding=" + System.getProperty("console.encoding"))
        println("default.charset=" + java.nio.charset.Charset.defaultCharset())
    }
}