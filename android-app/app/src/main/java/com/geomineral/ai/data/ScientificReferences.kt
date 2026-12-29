package com.geomineral.ai.data

import android.content.Context
import android.content.Intent
import android.net.Uri

data class ReferenceSourceLink(
    val name: String,
    val usage: String,
    val url: String
)

/**
 * Tautan referensi dataset ilmiah sesuai Bagian 6 Spesifikasi GeoMineral AI:
 * Mindat, RRUFF, USGS, Natural History Museum.
 */
object ScientificReferences {

    const val SIMON_SCHUSTER_URL = "https://archive.org/details/isbn_9780671244170"
    const val SIMON_SCHUSTER_CITATION =
        "Simon & Schuster's Guide to Rocks and Minerals (1978, ±607–608 hal., ISBN-13: 9780671244170)"

    val portalSources: List<ReferenceSourceLink> = listOf(
        ReferenceSourceLink(
            name = "Simon & Schuster's Guide to Rocks and Minerals (1978)",
            usage = "Panduan lapangan klasik (±607–608 halaman, ISBN-13: 9780671244170) — kunci identifikasi visual, sifat fisik, kristalografi, dan klasifikasi batuan/mineral",
            url = SIMON_SCHUSTER_URL
        ),
        ReferenceSourceLink(
            name = "Mindat.org",
            usage = "Referensi mineral, lokalitas, dan foto hand specimen",
            url = "https://www.mindat.org/"
        ),
        ReferenceSourceLink(
            name = "RRUFF Project",
            usage = "Referensi mineral dan data spektroskopi (Raman/XRD)",
            url = "https://rruff.info/"
        ),
        ReferenceSourceLink(
            name = "USGS Mineral Resources",
            usage = "Referensi geologi, batuan, dan sumber daya mineral",
            url = "https://www.usgs.gov/programs/mineral-resources-program"
        ),
        ReferenceSourceLink(
            name = "Natural History Museum",
            usage = "Koleksi mineral, batuan, dan dokumentasi ilmiah",
            url = "https://www.nhm.ac.uk/our-science/collections/mineralogy-collections.html"
        )
    )

    fun mindatSearchUrl(query: String): String =
        "https://www.mindat.org/search.php?search=${Uri.encode(toEnglishGeoTerm(query))}"

    fun rruffSearchUrl(query: String): String =
        "https://rruff.info/index.php/r=lookup_minerals/mineral=${Uri.encode(toEnglishGeoTerm(query))}"

    fun usgsSearchUrl(query: String): String =
        "https://www.usgs.gov/search?keywords=${Uri.encode(toEnglishGeoTerm(query))}"

    fun openUrl(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun toEnglishGeoTerm(indoName: String): String {
        val key = indoName.lowercase()
        return when {
            key.contains("emas") -> "Gold"
            key.contains("tembaga") -> "Copper"
            key.contains("belerang") -> "Sulfur"
            key.contains("grafit") -> "Graphite"
            key.contains("kuarsa") -> "Quartz"
            key.contains("kalsedon") || key.contains("agat") -> "Chalcedony"
            key.contains("ortoklas") -> "Orthoclase"
            key.contains("plagioklas") -> "Plagioclase"
            key.contains("biotit") -> "Biotite"
            key.contains("muskovit") -> "Muscovite"
            key.contains("hornblenda") -> "Hornblende"
            key.contains("piroksen") -> "Pyroxene"
            key.contains("olivin") -> "Olivine"
            key.contains("garnet") -> "Garnet"
            key.contains("turmalin") -> "Tourmaline"
            key.contains("talk") -> "Talc"
            key.contains("serpentin") && !key.contains("serpentinit") -> "Serpentine"
            key.contains("aktinolit") -> "Actinolite"
            key.contains("zeolit") -> "Zeolite"
            key.contains("kalsit") -> "Calcite"
            key.contains("dolomit") && !key.contains("batudolomit") -> "Dolomite"
            key.contains("malakit") -> "Malachite"
            key.contains("azurit") -> "Azurite"
            key.contains("siderit") -> "Siderite"
            key.contains("magnesit") -> "Magnesite"
            key.contains("fluorit") -> "Fluorite"
            key.contains("halit") -> "Halite"
            key.contains("barit") -> "Barite"
            key.contains("apatit") -> "Apatite"
            key.contains("pirit") && !key.contains("kalko") && !key.contains("arseno") -> "Pyrite"
            key.contains("kalkopirit") -> "Chalcopyrite"
            key.contains("arsenopirit") -> "Arsenopyrite"
            key.contains("sfalerit") -> "Sphalerite"
            key.contains("bornit") -> "Bornite"
            key.contains("molibdenit") -> "Molybdenite"
            key.contains("stibnit") -> "Stibnite"
            key.contains("sinabar") -> "Cinnabar"
            key.contains("galena") -> "Galena"
            key.contains("magnetit") -> "Magnetite"
            key.contains("hematit") -> "Hematite"
            key.contains("limonit") -> "Limonite"
            key.contains("kromit") -> "Chromite"
            key.contains("kasiterit") -> "Cassiterite"
            key.contains("bauksit") -> "Bauxite"
            key.contains("pirolusit") -> "Pyrolusite"
            key.contains("korundum") -> "Corundum"
            key.contains("klorit") -> "Chlorite"
            key.contains("kaolinit") -> "Kaolinite"
            key.contains("epidot") -> "Epidote"
            key.contains("gipsum") -> "Gypsum"
            key.contains("granit") -> "Granite"
            key.contains("pegmatit") -> "Pegmatite"
            key.contains("sienit") -> "Syenite"
            key.contains("diorit") -> "Diorite"
            key.contains("gabro") -> "Gabbro"
            key.contains("peridotit") -> "Peridotite"
            key.contains("basalt") -> "Basalt"
            key.contains("andesit") -> "Andesite"
            key.contains("dasit") -> "Dacite"
            key.contains("riolit") -> "Rhyolite"
            key.contains("obsidian") -> "Obsidian"
            key.contains("pumis") -> "Pumice"
            key.contains("skoria") -> "Scoria"
            key.contains("tuf") -> "Tuff"
            key.contains("batupasir") -> "Sandstone"
            key.contains("arkosa") -> "Arkose"
            key.contains("batulanau") -> "Siltstone"
            key.contains("batulempung") -> "Mudstone"
            key.contains("serpih") -> "Shale"
            key.contains("konglomerat") -> "Conglomerate"
            key.contains("breksi") -> "Breccia"
            key.contains("batugamping") -> "Limestone"
            key.contains("batudolomit") -> "Dolostone"
            key.contains("rijang") -> "Chert"
            key.contains("batubara") -> "Coal"
            key.contains("travertin") -> "Travertine"
            key.contains("filit") -> "Phyllite"
            key.contains("sekis") -> "Schist"
            key.contains("gneiss") -> "Gneiss"
            key.contains("migmatit") -> "Migmatite"
            key.contains("marmer") -> "Marble"
            key.contains("kuarsit") -> "Quartzite"
            key.contains("hornfels") -> "Hornfels"
            key.contains("amfibolit") -> "Amphibolite"
            key.contains("serpentinit") -> "Serpentinite"
            key.contains("skarn") -> "Skarn"
            key.contains("sabak") -> "Slate"
            else -> indoName
        }
    }
}
