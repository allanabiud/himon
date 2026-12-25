package com.allanabiud.himon.di

import android.content.Context
import com.allanabiud.himon.core.metro.metroGraph

val Context.appGraph get() = metroGraph<AppGraph>()
