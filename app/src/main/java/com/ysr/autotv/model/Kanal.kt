package com.ysr.autotv.model

data class Kanal(
    val id: String,
    val name: String,
    val url: String,
    val group: String = "Ulusal",
    val logo: String = ""
)

object DefaultChannels {
    val list = listOf(
        Kanal("1", "TRT 1", "https://trtcanlitv-lh.akamaihd.net/i/TRT1_1@181844/master.m3u8", "Ulusal"),
        Kanal("2", "TRT SPOR", "https://trtcanlitv-lh.akamaihd.net/i/TRTSPOR_1@181844/master.m3u8", "Spor"),
        Kanal("3", "TRT HABER", "https://trtcanlitv-lh.akamaihd.net/i/TRTHABER_1@181844/master.m3u8", "Haber & Ekonomi"),
        Kanal("4", "TRT COCUK", "https://trtcanlitv-lh.akamaihd.net/i/TRTCOCUK_1@181844/master.m3u8", "Cocuk"),
        Kanal("5", "TRT MUZIK", "https://trtcanlitv-lh.akamaihd.net/i/TRTMUZIK_1@181844/master.m3u8", "Muzik & Radyo"),
        Kanal("6", "TV8", "https://tv8-live.daioncdn.net/tv8/live.m3u8", "Ulusal"),
        Kanal("7", "24 TV", "https://turkmedya-live.ercdn.net/tv24/tv24.m3u8", "Haber & Ekonomi"),
        Kanal("8", "360 TV", "https://turkmedya-live.ercdn.net/tv360/tv360.m3u8", "Ulusal")
    )
}
