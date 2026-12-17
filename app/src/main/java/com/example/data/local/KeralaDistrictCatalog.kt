package com.example.data.local

import com.example.domain.models.DistrictInfo
import com.example.domain.models.MoodInfo

object KeralaDistrictCatalog {
    val moods: List<MoodInfo> = listOf(
        MoodInfo("Calm", "Calm", "ശാന്തത", listOf("Backwaters & Lakes", "Viewpoints", "Beaches")),
        MoodInfo("Adventure", "Adventure", "സാഹസികത", listOf("Hills", "Waterfalls", "Forests & Nature")),
        MoodInfo("Hidden Gems", "Hidden Gems", "അറിയപ്പെടാത്ത ഇടങ്ങൾ", listOf("Viewpoints", "Waterfalls", "Forests & Nature", "Caves & Nature")),
        MoodInfo("Nature", "Nature", "പ്രകൃതി", listOf("Forests & Nature", "Wildlife & Parks", "Caves & Nature")),
        MoodInfo("Waterfalls", "Waterfalls", "വെള്ളച്ചാട്ടങ്ങൾ", listOf("Waterfalls")),
        MoodInfo("Hills", "Hills", "മലനിരകൾ", listOf("Hills", "Viewpoints")),
        MoodInfo("Backwaters", "Backwaters", "കായലുകൾ", listOf("Backwaters & Lakes", "Dams & Lakes")),
        MoodInfo("Beaches", "Beaches", "കടൽത്തീരങ്ങൾ", listOf("Beaches")),
        MoodInfo("Heritage", "Heritage", "പൈതൃകം", listOf("Forts & Palaces", "Heritage & Landmarks", "Religious Places")),
        MoodInfo("Weekend Escapes", "Weekend Escapes", "വാരാന്ത്യ യാത്ര", listOf("Hills", "Backwaters & Lakes", "Beaches", "Waterfalls"))
    )

    val districts: List<DistrictInfo> = listOf(
        DistrictInfo(
            name = "Kasaragod",
            mlName = "കാസർഗോഡ്",
            region = "North",
            tagline = "Coastal forts, quiet estuaries & Ranipuram mist",
            taglineMl = "കോട്ടകളും ശാന്തമായ തീരങ്ങളും റാണിപുരത്തിന്റെ കുളിരും",
            latitude = 12.4996,
            longitude = 74.9869,
            mapNormalizedX = 0.21f,
            mapNormalizedY = 0.08f,
            highlights = listOf("Bekal Fort", "Ranipuram Hills", "Thaikadappuram Beach")
        ),
        DistrictInfo(
            name = "Kannur",
            mlName = "കണ്ണൂർ",
            region = "North",
            tagline = "Drive-in shores, hill plateaus & living folklore",
            taglineMl = "ഡ്രൈവ്-ഇൻ ബീച്ചും പൈതൽമലയും തെയ്യത്തിന്റെ നാടും",
            latitude = 11.8745,
            longitude = 75.3704,
            mapNormalizedX = 0.30f,
            mapNormalizedY = 0.16f,
            highlights = listOf("Palakkayam Thattu", "Meenkunnu Beach", "Ezharakund Waterfalls")
        ),
        DistrictInfo(
            name = "Wayanad",
            mlName = "വയനാട്",
            region = "North",
            tagline = "Misty Western Ghats, forest cascades & ancient caves",
            taglineMl = "മഞ്ഞുമൂടിയ കുന്നുകളും കാട്ടരുവികളും ഗുഹകളും",
            latitude = 11.6854,
            longitude = 76.1320,
            mapNormalizedX = 0.56f,
            mapNormalizedY = 0.20f,
            highlights = listOf("Soochipara Waterfalls", "Lakkidi View Point", "Edakkal Caves")
        ),
        DistrictInfo(
            name = "Kozhikode",
            mlName = "കോഴിക്കോട്",
            region = "North",
            tagline = "Spice coast heritage, quiet wetlands & hill viewpoints",
            taglineMl = "ചരിത്രമുറങ്ങുന്ന കടൽത്തീരവും ജാനകിക്കാടും തണ്ണീർത്തടങ്ങളും",
            latitude = 11.2588,
            longitude = 75.7804,
            mapNormalizedX = 0.39f,
            mapNormalizedY = 0.27f,
            highlights = listOf("Vayalada View Point", "Kadalundi Bird Sanctuary", "Janakikkad Forest")
        ),
        DistrictInfo(
            name = "Malappuram",
            mlName = "മലപ്പുറം",
            region = "North",
            tagline = "Nilambur teak valleys, river estuaries & ridge viewpoints",
            taglineMl = "നിലമ്പൂർ കാടുകളും നദീതീരങ്ങളും മലമുകളിലെ കാഴ്ചകളും",
            latitude = 11.0510,
            longitude = 76.0711,
            mapNormalizedX = 0.49f,
            mapNormalizedY = 0.34f,
            highlights = listOf("Nedumkayam Rain Forest", "Kozhippara Waterfalls", "Vallikunnu Beach")
        ),
        DistrictInfo(
            name = "Palakkad",
            mlName = "പാലക്കാട്",
            region = "Central",
            tagline = "Mountain gaps, silent rainforests & Nelliyampathy ridges",
            taglineMl = "ചുരങ്ങളും നിശ്ശബ്ദ താഴ്‌വരകളും നെല്ലിയാമ്പതിയും",
            latitude = 10.7867,
            longitude = 76.6548,
            mapNormalizedX = 0.69f,
            mapNormalizedY = 0.39f,
            highlights = listOf("Nelliyampathy", "Dhoni Waterfalls", "Meenvallam Waterfall")
        ),
        DistrictInfo(
            name = "Thrissur",
            mlName = "തൃശ്ശൂർ",
            region = "Central",
            tagline = "Thundering forest waterfalls, cultural landmarks & dams",
            taglineMl = "അതിരാപ്പിള്ളി വെള്ളച്ചാട്ടവും പൈതൃക ക്ഷേത്രങ്ങളും",
            latitude = 10.5276,
            longitude = 76.2144,
            mapNormalizedX = 0.50f,
            mapNormalizedY = 0.46f,
            highlights = listOf("Athirappilly Water Falls", "Vazhachal Waterfalls", "Sakthan Thampuran Palace")
        ),
        DistrictInfo(
            name = "Ernakulam",
            mlName = "എറണാകുളം",
            region = "Central",
            tagline = "Islands, historic Fort Kochi & hidden forest waterfalls",
            taglineMl = "ഫോർട്ട് കൊച്ചിയും കടമക്കുടി തുരുത്തുകളും കാട്ടരുവികളും",
            latitude = 9.9816,
            longitude = 76.2999,
            mapNormalizedX = 0.48f,
            mapNormalizedY = 0.56f,
            highlights = listOf("Kadamakkudy", "Cherai Beach", "Mattancherry Palace")
        ),
        DistrictInfo(
            name = "Idukki",
            mlName = "ഇടുക്കി",
            region = "Central",
            tagline = "High-range tea ridges, shola forests & dramatic viewpoints",
            taglineMl = "മൂന്നാറും വാഗമണ്ണും തേക്കടിയും ഉയരങ്ങളിലെ കാഴ്ചകളും",
            latitude = 9.8494,
            longitude = 76.9683,
            mapNormalizedX = 0.74f,
            mapNormalizedY = 0.58f,
            highlights = listOf("Vagamon Meadows", "Periyar National Park", "Uluppuni Top Station")
        ),
        DistrictInfo(
            name = "Kottayam",
            mlName = "കോട്ടയം",
            region = "Central",
            tagline = "Hilltop meadows, lakeside sunsets & historic sanctuaries",
            taglineMl = "ഇലവീഴാപൂഞ്ചിറയും മാലാരിക്കലും മാർമല വെള്ളച്ചാട്ടവും",
            latitude = 9.5916,
            longitude = 76.5222,
            mapNormalizedX = 0.56f,
            mapNormalizedY = 0.66f,
            highlights = listOf("Ilaveezhapoonchira", "Marmala Waterfalls", "Malarikkal Sunrise")
        ),
        DistrictInfo(
            name = "Alappuzha",
            mlName = "ആലപ്പുഴ",
            region = "South",
            tagline = "Lagoon canals, serene beaches & timeless backwater life",
            taglineMl = "കായൽ പരപ്പുകളും മാരാരി തീരവും ആലപ്പുഴ വിളക്കുമാടവും",
            latitude = 9.4981,
            longitude = 76.3388,
            mapNormalizedX = 0.44f,
            mapNormalizedY = 0.71f,
            highlights = listOf("Alleppey Backwaters", "Alappuzha Light House", "Ottamassery Beach")
        ),
        DistrictInfo(
            name = "Pathanamthitta",
            mlName = "പത്തനംതിട്ട",
            region = "South",
            tagline = "Deep forest cascades, riverside sunsets & sacred hills",
            taglineMl = "പെരുന്തേനരുവിയും കാനന വെള്ളച്ചാട്ടങ്ങളും ഗവിയും",
            latitude = 9.2648,
            longitude = 76.7870,
            mapNormalizedX = 0.66f,
            mapNormalizedY = 0.75f,
            highlights = listOf("Chelikkuzhy Waterfalls", "Chengara Blapila Waterfalls", "Sunset Viewpoint Vengal")
        ),
        DistrictInfo(
            name = "Kollam",
            mlName = "കൊല്ലം",
            region = "South",
            tagline = "Emerald forest falls, coastal cliffs & freshwater lakes",
            taglineMl = "പാലരുവിയും ശാസ്താംകോട്ട കായലും കുംഭാവുരുട്ടിയും",
            latitude = 8.8932,
            longitude = 76.6141,
            mapNormalizedX = 0.58f,
            mapNormalizedY = 0.83f,
            highlights = listOf("Palaruvi Waterfalls", "Kumbhavurutty Falls", "Manalar Waterfalls")
        ),
        DistrictInfo(
            name = "Thiruvananthapuram",
            mlName = "തിരുവനന്തപുരം",
            region = "South",
            tagline = "Southern cliffs, coastal temples & Poovar estuaries",
            taglineMl = "വർക്കലയും കോവളവും പൂവാറും പൈതൃക നഗരവും",
            latitude = 8.5241,
            longitude = 76.9366,
            mapNormalizedX = 0.66f,
            mapNormalizedY = 0.92f,
            highlights = listOf("Sree Padmanabhaswamy Temple", "Poovar Backwater Cruise", "Aazhimala Shiva Temple")
        )
    )

    val categories: List<String> = listOf(
        "Hills",
        "Waterfalls",
        "Beaches",
        "Backwaters & Lakes",
        "Viewpoints",
        "Forests & Nature",
        "Wildlife & Parks",
        "Forts & Palaces",
        "Religious Places",
        "Heritage & Landmarks",
        "Dams & Lakes",
        "Caves & Nature"
    )

    fun districtByName(name: String): DistrictInfo? =
        districts.firstOrNull { it.name.equals(name, ignoreCase = true) }

    fun regionForDistrict(district: String): String =
        districtByName(district)?.region ?: "Central"

    fun translateDistrict(district: String, languageCode: String): String {
        if (languageCode != "ml") return district
        return districtByName(district)?.mlName ?: district
    }

    fun translateCategory(category: String, languageCode: String): String {
        if (languageCode != "ml") return category
        return when (category) {
            "Hills" -> "മലനിരകൾ"
            "Waterfalls" -> "വെള്ളച്ചാട്ടങ്ങൾ"
            "Beaches" -> "കടൽത്തീരങ്ങൾ"
            "Backwaters & Lakes" -> "കായലുകളും തടാകങ്ങളും"
            "Viewpoints" -> "വ്യൂ പോയിന്റുകൾ"
            "Forests & Nature" -> "വനവും പ്രകൃതിയും"
            "Wildlife & Parks" -> "വന്യജീവി സങ്കേതങ്ങൾ"
            "Forts & Palaces" -> "കോട്ടകളും കൊട്ടാരങ്ങളും"
            "Religious Places" -> "തീർത്ഥാടന കേന്ദ്രങ്ങൾ"
            "Heritage & Landmarks" -> "പൈതൃക ഇടങ്ങൾ"
            "Dams & Lakes" -> "അണക്കെട്ടുകൾ"
            "Caves & Nature" -> "ഗുഹകൾ"
            else -> category
        }
    }

    // Approximate western & eastern Kerala outline coordinates (lat, lng) for the interactive vector map
    val keralaOutlineLatLng: List<Pair<Double, Double>> = listOf(
        12.79 to 74.88,
        12.48 to 74.98,
        11.98 to 75.28,
        11.45 to 75.66,
        10.95 to 75.88,
        10.32 to 76.11,
        9.96 to 76.23,
        9.50 to 76.31,
        8.92 to 76.54,
        8.45 to 76.89,
        8.29 to 77.09,
        8.55 to 77.21,
        9.15 to 77.26,
        9.62 to 77.24,
        10.22 to 77.22,
        10.68 to 76.88,
        11.05 to 76.48,
        11.65 to 76.36,
        12.15 to 75.88,
        12.68 to 75.34
    )
}
