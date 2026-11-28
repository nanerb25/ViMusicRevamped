package com.nanerbs25.vimusicrevamped.providers.sponsorblock.models

enum class Category(val wireValue: String) {
    Sponsor("sponsor"), SelfPromotion("selfpromo"), Interaction("interaction"),
    Intro("intro"), Outro("outro"), Preview("preview"), OfftopicMusic("music_offtopic"),
    Filler("filler")
}
