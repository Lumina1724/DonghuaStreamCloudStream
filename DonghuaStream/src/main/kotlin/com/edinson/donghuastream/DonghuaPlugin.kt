package com.edinson.donghuastream
import com.lagradost.cloudstream3.plugins.BasePlugin
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin
@CloudstreamPlugin
class DonghuaPlugin : BasePlugin() {
    override fun load() { registerMainAPI(DonghuaProvider()) }
}
