package com.screenscape

import com.lagradost.cloudstream3.plugins.BasePlugin
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin

@CloudstreamPlugin
class ScreenScapePlugin : BasePlugin() {
    override fun load() {
        registerMainAPI(ScreenScapeProvider())
    }
}
