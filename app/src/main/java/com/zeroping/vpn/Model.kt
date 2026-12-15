package com.zeroping.vpn

enum class Protocol(val title: String) {
    VLESS("VLESS"), VMESS("VMess"), TROJAN("Trojan"), SS("Shadowsocks"),
    HYSTERIA2("Hysteria2"), TUIC("TUIC"), WIREGUARD("WireGuard"),
    AMNEZIA("AmneziaWG"), OPENVPN("OpenVPN"), UNKNOWN("Unknown");

    companion object {
        fun from(raw: String): Protocol = when (raw.lowercase()) {
            "vless" -> VLESS
            "vmess" -> VMESS
            "trojan" -> TROJAN
            "ss", "shadowsocks" -> SS
            "hysteria2", "hy2" -> HYSTERIA2
            "tuic" -> TUIC
            "wireguard", "wg" -> WIREGUARD
            "amnezia", "amneziawg" -> AMNEZIA
            "openvpn", "ovpn" -> OPENVPN
            else -> UNKNOWN
        }
    }
}

data class Server(
    val name: String,
    val ping: Int = -1,
    val protocol: Protocol = Protocol.UNKNOWN,
    val outboundJson: String = "",
    val rawLink: String = "",
)
