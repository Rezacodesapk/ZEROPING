package com.zeroping.vpn.engine

import org.json.JSONArray
import org.json.JSONObject

object SingBoxConfigBuilder {
    fun build(outboundJson: String, tag: String = "proxy"): String {
        val outbound = JSONObject(outboundJson)
        if (!outbound.has("tag")) outbound.put("tag", tag)

        val config = JSONObject().apply {
            put("log", JSONObject().put("level", "info"))
            put("dns", JSONObject().apply {
                put("servers", JSONArray().put(JSONObject().apply {
                    put("tag", "dns-remote")
                    put("address", "1.1.1.1")
                    put("detour", tag)
                }).put(JSONObject().apply {
                    put("tag", "dns-local")
                    put("address", "local")
                }))
                put("rules", JSONArray().put(JSONObject().apply {
                    put("outbound", "any")
                    put("server", "dns-remote")
                }))
                put("final", "dns-remote")
            })
            put("inbounds", JSONArray().put(JSONObject().apply {
                put("type", "tun")
                put("tag", "tun-in")
                put("interface_name", "tun0")
                put("address", JSONArray().put("172.19.0.1/30"))
                put("mtu", 9000)
                put("auto_route", true)
                put("strict_route", true)
                put("stack", "mixed")
                put("sniff", true)
            }))
            put("outbounds", JSONArray()
                .put(outbound)
                .put(JSONObject().put("type", "direct").put("tag", "direct"))
                .put(JSONObject().put("type", "block").put("tag", "block"))
            )
            put("route", JSONObject().apply {
                put("auto_detect_interface", true)
                put("final", tag)
                put("rules", JSONArray()
                    .put(JSONObject().put("protocol", "dns").put("action", "hijack-dns"))
                    .put(JSONObject().put("ip_is_private", true).put("outbound", "direct"))
                )
            })
        }
        return config.toString()
    }
}
