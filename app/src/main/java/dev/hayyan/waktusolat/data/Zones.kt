package dev.hayyan.waktusolat.data

/** One JAKIM prayer-time zone (kod zon + negeri + daerah covered). */
data class ZoneInfo(
    val code: String,
    val negeri: String,
    val daerah: String,
)

/**
 * Vendored copy of the official JAKIM zone list (60 zones), so the picker works offline.
 * Source: https://api.waktusolat.app/zones (mirror of the JAKIM list).
 */
object Zones {

    const val DEFAULT = "TRG01"

    const val NEGERI_DEFAULT = "Terengganu"


    val all: List<ZoneInfo> = listOf(
        ZoneInfo("JHR01", "Johor", "Pulau Aur dan Pulau Pemanggil"),
        ZoneInfo("JHR02", "Johor", "Johor Bahru, Kota Tinggi, Mersing, Kulai"),
        ZoneInfo("JHR03", "Johor", "Kluang, Pontian"),
        ZoneInfo("JHR04", "Johor", "Batu Pahat, Muar, Segamat, Gemas Johor, Tangkak"),
        ZoneInfo("KDH01", "Kedah", "Kota Setar, Kubang Pasu, Pokok Sena (Daerah Kecil)"),
        ZoneInfo("KDH02", "Kedah", "Kuala Muda, Yan, Pendang"),
        ZoneInfo("KDH03", "Kedah", "Padang Terap, Sik"),
        ZoneInfo("KDH04", "Kedah", "Baling"),
        ZoneInfo("KDH05", "Kedah", "Bandar Baharu, Kulim"),
        ZoneInfo("KDH06", "Kedah", "Langkawi"),
        ZoneInfo("KDH07", "Kedah", "Puncak Gunung Jerai"),
        ZoneInfo("KTN01", "Kelantan", "Bachok, Kota Bharu, Machang, Pasir Mas, Pasir Puteh, Tanah Merah, Tumpat, Kuala Krai, Mukim Chiku"),
        ZoneInfo("KTN02", "Kelantan", "Gua Musang (Daerah Galas Dan Bertam), Jeli, Jajahan Kecil Lojing"),
        ZoneInfo("MLK01", "Melaka", "SELURUH NEGERI MELAKA"),
        ZoneInfo("NGS01", "Negeri Sembilan", "Tampin, Jempol"),
        ZoneInfo("NGS02", "Negeri Sembilan", "Jelebu, Kuala Pilah, Rembau"),
        ZoneInfo("NGS03", "Negeri Sembilan", "Port Dickson, Seremban"),
        ZoneInfo("PHG01", "Pahang", "Pulau Tioman"),
        ZoneInfo("PHG02", "Pahang", "Kuantan, Pekan, Muadzam Shah"),
        ZoneInfo("PHG03", "Pahang", "Jerantut, Temerloh, Maran, Bera, Chenor, Jengka"),
        ZoneInfo("PHG04", "Pahang", "Bentong, Lipis, Raub"),
        ZoneInfo("PHG05", "Pahang", "Genting Sempah, Janda Baik, Bukit Tinggi"),
        ZoneInfo("PHG06", "Pahang", "Cameron Highlands, Genting Higlands, Bukit Fraser"),
        ZoneInfo("PHG07", "Pahang", "Zon Khas Daerah Rompin, (Mukim Rompin, Mukim Endau, Mukim Pontian)"),
        ZoneInfo("PLS01", "Perlis", "SELURUH NEGERI PERLIS"),
        ZoneInfo("PNG01", "Pulau Pinang", "SELURUH NEGERI PULAU PINANG"),
        ZoneInfo("PRK01", "Perak", "Tapah, Slim River, Tanjung Malim"),
        ZoneInfo("PRK02", "Perak", "Kuala Kangsar, Sg. Siput , Ipoh, Batu Gajah, Kampar"),
        ZoneInfo("PRK03", "Perak", "Lenggong, Pengkalan Hulu, Grik"),
        ZoneInfo("PRK04", "Perak", "Temengor, Belum"),
        ZoneInfo("PRK05", "Perak", "Kg Gajah, Teluk Intan, Bagan Datuk, Seri Iskandar, Beruas, Parit, Lumut, Sitiawan, Pulau Pangkor"),
        ZoneInfo("PRK06", "Perak", "Selama, Taiping, Bagan Serai, Parit Buntar"),
        ZoneInfo("PRK07", "Perak", "Bukit Larut"),
        ZoneInfo("SBH01", "Sabah", "Bahagian Sandakan (Timur), Bukit Garam, Semawang, Temanggong, Tambisan, Bandar Sandakan, Sukau"),
        ZoneInfo("SBH02", "Sabah", "Beluran, Telupid, Pinangah, Terusan, Kuamut, Bahagian Sandakan (Barat)"),
        ZoneInfo("SBH03", "Sabah", "Lahad Datu, Silabukan, Kunak, Sahabat, Semporna, Tungku, Bahagian Tawau (Timur)"),
        ZoneInfo("SBH04", "Sabah", "Bandar Tawau, Balong, Merotai, Kalabakan, Bahagian Tawau (Barat)"),
        ZoneInfo("SBH05", "Sabah", "Kudat, Kota Marudu, Pitas, Pulau Banggi, Bahagian Kudat"),
        ZoneInfo("SBH06", "Sabah", "Gunung Kinabalu"),
        ZoneInfo("SBH07", "Sabah", "Kota Kinabalu, Ranau, Kota Belud, Tuaran, Penampang, Papar, Putatan, Bahagian Pantai Barat"),
        ZoneInfo("SBH08", "Sabah", "Pensiangan, Keningau, Tambunan, Nabawan, Bahagian Pendalaman (Atas)"),
        ZoneInfo("SBH09", "Sabah", "Beaufort, Kuala Penyu, Sipitang, Tenom, Long Pasia, Membakut, Weston, Bahagian Pendalaman (Bawah)"),
        ZoneInfo("SGR01", "Selangor", "Gombak, Petaling, Sepang, Hulu Langat, Hulu Selangor, Shah Alam"),
        ZoneInfo("SGR02", "Selangor", "Kuala Selangor, Sabak Bernam"),
        ZoneInfo("SGR03", "Selangor", "Klang, Kuala Langat"),
        ZoneInfo("SWK01", "Sarawak", "Limbang, Lawas, Sundar, Trusan"),
        ZoneInfo("SWK02", "Sarawak", "Miri, Niah, Bekenu, Sibuti, Marudi"),
        ZoneInfo("SWK03", "Sarawak", "Pandan, Belaga, Suai, Tatau, Sebauh, Bintulu"),
        ZoneInfo("SWK04", "Sarawak", "Sibu, Mukah, Dalat, Song, Igan, Oya, Balingian, Kanowit, Kapit"),
        ZoneInfo("SWK05", "Sarawak", "Sarikei, Matu, Julau, Rajang, Daro, Bintangor, Belawai"),
        ZoneInfo("SWK06", "Sarawak", "Lubok Antu, Sri Aman, Roban, Debak, Kabong, Lingga, Engkelili, Betong, Spaoh, Pusa, Saratok"),
        ZoneInfo("SWK07", "Sarawak", "Serian, Simunjan, Samarahan, Sebuyau, Meludam"),
        ZoneInfo("SWK08", "Sarawak", "Kuching, Bau, Lundu, Sematan"),
        ZoneInfo("SWK09", "Sarawak", "Zon Khas (Kampung Patarikan)"),
        ZoneInfo("TRG01", "Terengganu", "Kuala Terengganu, Marang, Kuala Nerus"),
        ZoneInfo("TRG02", "Terengganu", "Besut, Setiu"),
        ZoneInfo("TRG03", "Terengganu", "Hulu Terengganu"),
        ZoneInfo("TRG04", "Terengganu", "Dungun, Kemaman"),
        ZoneInfo("WLY01", "Wilayah Persekutuan", "Kuala Lumpur, Putrajaya"),
        ZoneInfo("WLY02", "Wilayah Persekutuan", "Labuan"),
    )


    fun byCode(code: String): ZoneInfo? = all.firstOrNull { it.code == code }

    /** States in display order: the user's own state first, then the rest alphabetically. */
    val negeriOrder: List<String> =
        listOf(NEGERI_DEFAULT) + all.map { it.negeri }.distinct().filter { it != NEGERI_DEFAULT }.sorted()

    fun grouped(): List<Pair<String, List<ZoneInfo>>> =
        negeriOrder.map { negeri -> negeri to all.filter { it.negeri == negeri } }

}
