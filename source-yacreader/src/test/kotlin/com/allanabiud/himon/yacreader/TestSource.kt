package com.allanabiud.himon.yacreader

import com.allanabiud.himon.source.SourceSymbol
import okhttp3.OkHttpClient

internal fun yacReader(address: String) = YacReader(
    id = 1,
    name = "YACReader",
    symbol = SourceSymbol.YACREADER,
    address = address,
    sessionPrefix = "test",
    appClient = { OkHttpClient() },
)
