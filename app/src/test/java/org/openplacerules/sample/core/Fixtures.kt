package org.openplacerules.sample.core

object Fixtures {
    fun read(name: String): String =
        requireNotNull(javaClass.classLoader!!.getResource(name)) { "missing fixture $name" }.readText()
}
