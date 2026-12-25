package com.allanabiud.himon.source

/**
 * The entry point of an extension. Its manifest names the class that implements this, which needs a constructor without
 * parameters.
 */
interface Extension {

    fun createSources(context: SourceContext): List<Source>
}
