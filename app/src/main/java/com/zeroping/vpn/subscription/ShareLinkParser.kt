package com.zeroping.vpn.subscription

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder

object ShareLinkParser {

    data class Node(
        val name: String,
        val protocol: String,
        val rawLink: String,
        val outboundJson: String,
    )

    fun parseSubscriptionBody(body: String): List<Node> {
        val text = body.trim()
        if (text.isEmpty()) return emptyList()
        val decoded = tryDecodeBase64(text) ?: text
        val lines = decoded.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
        val nodes = mutableListOf<Node>()
        for (line in lines) {
            parseSingle(line)?.let { nodes += it }
        }
        if (nodes.isEmpty() && (text.startsWith("{") || text.startsWith("["))) {
            try {
                val arr = if (text.startsWith("[")) JSONArray(text) else JSONObject(text).optJSONArray("outbounds")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val type = o.optString("type")
                        if (type in listOf("direct", "block", "dns", "selector", "urltest")) continue
                        val tag = o.optString("tag", "node-$i")
                        nodes += Node(tag, type, o.toString(), o.toString())
                    }
                }
            } catch (_: Exception) {}
        }
        return nodes
    }

    fun parseSingle(link: String): Node? {
        val s = link.trim()
        return when {
            s.startsWith("vless://") -> parseVless(s)
            s.startsWith("vmess://") -> parseVmess(s)
            s.startsWith("trojan://") -> parseTrojan(s)
            s.startsWith("ss://") -> parseSs(s)
            s.startsWith("hysteria2://") || s.startsWith("hy2://") -> parseHy2(s)
            s.startsWith("tuic://") -> parseTuic(s)
            s.startsWith("wg://") || s.startsWith("wireguard://") -> parseWg(s)
            s.startsWith("{") -> {
                try {
                    val o = JSONObject(s)
                    Node(o.optString("tag", "node"), o.optString("type", "unknown"), s, s)
                } catch (_: Exception) { null }
            }
            else -> null
        }
    }

    private fun parseVless(link: String): Node? {
        return try {
            val uri = URI(link)
            val uuid = uri.userInfo ?: return null
            val host = uri.host ?: return null
            val port = if (uri.port > 0) uri.port else 443
            val q = queryMap(uri.rawQuery)
            val name = uri.fragment?.let { URLDecoder.decode(it, "UTF-8") } ?: "$host:$port"
            val security = q["security"] ?: "none"
            val network = q["type"] ?: "tcp"
            val outbound = JSONObject().apply {
                put("type", "vless")
                put("tag", "proxy")
                put("server", host)
                put("server_port", port)
                put("uuid", uuid)
                put("flow", q["flow"] ?: "")
                put("tls", JSONObject().apply {
                    put("enabled", security == "tls" || security == "reality")
                    put("server_name", q["sni"] ?: host)
                    put("insecure", q["allowInsecure"] == "1")
                    if (security == "reality") {
                        put("reality", JSONObject().apply {
                            put("enabled", true)
                            put("public_key", q["pbk"] ?: "")
                            put("short_id", q["sid"] ?: "")
                        })
                    }
                })
                put("transport", JSONObject().apply {
                    put("type", network)
                    if (network == "ws") {
                        put("path", q["path"] ?: "/")
                        put("headers", JSONObject().put("Host", q["host"] ?: host))
                    }
                    if (network == "grpc") {
                        put("service_name", q["serviceName"] ?: "")
                    }
                })
            }
            Node(name, "vless", link, outbound.toString())
        } catch (_: Exception) { null }
    }

    private fun parseVmess(link: String): Node? {
        return try {
            val b64 = link.removePrefix("vmess://")
            val json = String(Base64.decode(b64, Base64.DEFAULT or Base64.URL_SAFE or Base64.NO_WRAP))
            val o = JSONObject(json)
            val host = o.optString("add")
            val port = o.optInt("port", 443)
            val name = o.optString("ps").ifBlank { "$host:$port" }
            val outbound = JSONObject().apply {
                put("type", "vmess")
                put("tag", "proxy")
                put("server", host)
                put("server_port", port)
                put("uuid", o.optString("id"))
                put("security", o.optString("scy", "auto"))
                put("alter_id", o.optInt("aid", 0))
                val tls = o.optString("tls")
                put("tls", JSONObject().apply {
                    put("enabled", tls == "tls")
                    put("server_name", o.optString("sni").ifBlank { host })
                })
                val net = o.optString("net", "tcp")
                put("transport", JSONObject().apply {
                    put("type", net)
                    if (net == "ws") {
                        put("path", o.optString("path", "/"))
                        put("headers", JSONObject().put("Host", o.optString("host").ifBlank { host }))
                    }
                })
            }
            Node(name, "vmess", link, outbound.toString())
        } catch (_: Exception) { null }
    }

    private fun parseTrojan(link: String): Node? {
        return try {
            val uri = URI(link)
            val password = uri.userInfo ?: return null
            val host = uri.host ?: return null
            val port = if (uri.port > 0) uri.port else 443
            val q = queryMap(uri.rawQuery)
            val name = uri.fragment?.let { URLDecoder.decode(it, "UTF-8") } ?: "$host:$port"
            val outbound = JSONObject().apply {
                put("type", "trojan")
                put("tag", "proxy")
                put("server", host)
                put("server_port", port)
                put("password", password)
                put("tls", JSONObject().apply {
                    put("enabled", true)
                    put("server_name", q["sni"] ?: host)
                    put("insecure", q["allowInsecure"] == "1")
                })
            }
            Node(name, "trojan", link, outbound.toString())
        } catch (_: Exception) { null }
    }

    private fun parseSs(link: String): Node? {
        return try {
            val rest = link.removePrefix("ss://")
            val ssParts = if ("#" in rest) rest.split("#", limit = 2) else listOf(rest)
            val main = ssParts[0]
            val namePart = ssParts.getOrNull(1)
            val name = namePart?.let { URLDecoder.decode(it, "UTF-8") }
            val decoded = tryDecodeBase64(main) ?: main
            val uri = if (decoded.startsWith("ss://")) URI(decoded) else URI("ss://$decoded")
            val user = uri.userInfo ?: return null
            val methodPass = user.split(":", limit = 2)
            val method = methodPass[0]
            val password = methodPass.getOrElse(1) { "" }
            val host = uri.host ?: return null
            val port = if (uri.port > 0) uri.port else 8388
            val outbound = JSONObject().apply {
                put("type", "shadowsocks")
                put("tag", "proxy")
                put("server", host)
                put("server_port", port)
                put("method", method)
                put("password", password)
            }
            Node(name ?: "$host:$port", "ss", link, outbound.toString())
        } catch (_: Exception) { null }
    }

    private fun parseHy2(link: String): Node? {
        return try {
            val uri = URI(link.replace("hy2://", "hysteria2://"))
            val password = uri.userInfo ?: return null
            val host = uri.host ?: return null
            val port = if (uri.port > 0) uri.port else 443
            val q = queryMap(uri.rawQuery)
            val name = uri.fragment?.let { URLDecoder.decode(it, "UTF-8") } ?: "$host:$port"
            val outbound = JSONObject().apply {
                put("type", "hysteria2")
                put("tag", "proxy")
                put("server", host)
                put("server_port", port)
                put("password", password)
                put("tls", JSONObject().apply {
                    put("enabled", true)
                    put("server_name", q["sni"] ?: host)
                    put("insecure", q["insecure"] == "1")
                })
            }
            Node(name, "hysteria2", link, outbound.toString())
        } catch (_: Exception) { null }
    }

    private fun parseTuic(link: String): Node? {
        return try {
            val uri = URI(link)
            val userInfo = uri.userInfo ?: return null
            val parts = userInfo.split(":", limit = 2)
            val uuid = parts[0]
            val password = parts.getOrElse(1) { "" }
            val host = uri.host ?: return null
            val port = if (uri.port > 0) uri.port else 443
            val q = queryMap(uri.rawQuery)
            val name = uri.fragment?.let { URLDecoder.decode(it, "UTF-8") } ?: "$host:$port"
            val outbound = JSONObject().apply {
                put("type", "tuic")
                put("tag", "proxy")
                put("server", host)
                put("server_port", port)
                put("uuid", uuid)
                put("password", password)
                put("tls", JSONObject().apply {
                    put("enabled", true)
                    put("server_name", q["sni"] ?: host)
                })
            }
            Node(name, "tuic", link, outbound.toString())
        } catch (_: Exception) { null }
    }

    private fun parseWg(link: String): Node? {
        return try {
            val uri = URI(link.replace("wg://", "wireguard://"))
            val host = uri.host ?: return null
            val port = if (uri.port > 0) uri.port else 51820
            val q = queryMap(uri.rawQuery)
            val name = uri.fragment?.let { URLDecoder.decode(it, "UTF-8") } ?: "$host:$port"
            val outbound = JSONObject().apply {
                put("type", "wireguard")
                put("tag", "proxy")
                put("server", host)
                put("server_port", port)
                put("private_key", q["privateKey"] ?: q["private"] ?: "")
                put("peer_public_key", q["publicKey"] ?: q["peer"] ?: "")
                put("pre_shared_key", q["psk"] ?: "")
                put("local_address", JSONArray().put(q["address"] ?: "10.0.0.2/32"))
            }
            Node(name, "wireguard", link, outbound.toString())
        } catch (_: Exception) { null }
    }

    private fun queryMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split("&").mapNotNull {
            val p = it.split("=", limit = 2)
            if (p.isEmpty()) null
            else p[0] to URLDecoder.decode(p.getOrElse(1) { "" }, "UTF-8")
        }.toMap()
    }

    private fun tryDecodeBase64(s: String): String? {
        return try {
            val cleaned = s.replace("\\s".toRegex(), "")
            val bytes = Base64.decode(cleaned, Base64.DEFAULT or Base64.URL_SAFE or Base64.NO_WRAP)
            String(bytes)
        } catch (_: Exception) { null }
    }
}
