package com.chetopad

internal data class KitSound(val name: String, val file: String) {
    val source: String get() = "asset:boom_bap/$file.wav"
}

internal val boomKit = listOf(
    KitSound("KICK DUST", "kick_dust"), KitSound("KICK DEEP", "kick_deep"),
    KitSound("KICK PUNCH", "kick_punch"), KitSound("KICK VINYL", "kick_vinyl"),
    KitSound("SNARE DRY", "snare_dry"), KitSound("SNARE CRACK", "snare_crack"),
    KitSound("SNARE GRIT", "snare_grit"), KitSound("RIM", "snare_rim"),
    KitSound("HAT CLOSED", "hat_closed"), KitSound("HAT DUST", "hat_dust"),
    KitSound("HAT OPEN", "hat_open"), KitSound("RIDE DARK", "ride_dark"),
    KitSound("BASS C2", "bass_c"), KitSound("BASS Eb2", "bass_eb"),
    KitSound("BASS F2", "bass_f"), KitSound("BASS G2", "bass_g"),
    KitSound("KICK KNOCK", "kick_knock"), KitSound("SNARE GHOST", "snare_ghost"),
    KitSound("SNARE ROOM", "snare_room"), KitSound("CRASH DUST", "crash_dust"),
    KitSound("SHAKER", "shaker"), KitSound("BASS Ab2", "bass_ab"),
    KitSound("BASS Bb2", "bass_bb"), KitSound("SUB C2", "bass_sub_c")
)
