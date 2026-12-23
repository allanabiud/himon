package app.himon.di

import android.content.Context
import app.himon.core.metro.metroGraph

val Context.appGraph get() = metroGraph<AppGraph>()
