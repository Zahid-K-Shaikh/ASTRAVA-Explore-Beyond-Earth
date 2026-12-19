package com.astrava.explorer.core.astronomy

import com.astrava.explorer.R

data class CatalogEntry(
    val id: String,
    val name: String,
    val designation: String,
    val category: String, // planet, star, galaxy, nebula, constellation, satellite
    val subType: String,
    val constellation: String?,
    val raHours: Double?,
    val decDegrees: Double?,
    val magnitude: Double?,
    val distanceLabel: String,
    val diameterLabel: String?,
    val massLabel: String?,
    val temperatureLabel: String?,
    val orbitalPeriodLabel: String?,
    val discoveryInfo: String,
    val description: String,
    val facts: List<String>,
    val drawableRes: Int? = null,
)

data class ConstellationSegment(
    val constellation: String,
    val fromStarId: String,
    val toStarId: String,
)

object StarCatalogData {
    val deepSkyAndStars: List<CatalogEntry> = listOf(
        CatalogEntry(
            "sirius", "Sirius", "α Canis Majoris (HIP 32349)", "star", "Binary Star (A1V + DA2)",
            "Canis Major", 6.7525, -16.7161, -1.46, "8.60 light-years", "2.38M km", "2.063 M☉", "9,940 K", "50.1 yr",
            "Known since antiquity", "The brightest star in Earth's night sky, paired with white dwarf Sirius B.",
            listOf("Emits ~25.4× the luminosity of the Sun.", "Used in ancient Egypt to predict Nile floods."),
            R.drawable.astrava_night_sky_hero,
        ),
        CatalogEntry(
            "betelgeuse", "Betelgeuse", "α Orionis (HIP 27989)", "star", "Red Supergiant (M1-M2)",
            "Orion", 5.9195, 7.4071, 0.50, "548 light-years", "1.06B km", "16.5–19 M☉", "3,600 K", null,
            "Known since antiquity", "A vast red supergiant marking Orion's eastern shoulder.",
            listOf("Its 2019–2020 Great Dimming came from an ejected dust cloud."),
        ),
        CatalogEntry(
            "rigel", "Rigel", "β Orionis (HIP 24436)", "star", "Blue Supergiant (B8Ia)",
            "Orion", 5.2423, -8.2016, 0.13, "863 light-years", "109.8M km", "~21 M☉", "12,100 K", null,
            "Known since antiquity", "A blazing blue supergiant forming Orion's bright southwestern foot.",
            listOf("Illuminates the nearby Witch Head reflection nebula."),
        ),
        CatalogEntry("bellatrix", "Bellatrix", "γ Orionis", "star", "Blue Giant (B2III)", "Orion", 5.4189, 6.3497, 1.64, "250 light-years", null, "7.7 M☉", "22,000 K", null, "Known since antiquity", "Marks Orion's western shoulder.", listOf("Latin for 'female warrior'.")),
        CatalogEntry("alnitak", "Alnitak", "ζ Orionis", "star", "Triple Star (O9.5Iab)", "Orion", 5.6793, -1.9426, 1.77, "1,260 light-years", null, "33 M☉", "29,500 K", null, "Known since antiquity", "Easternmost star of Orion's Belt.", listOf("Sits near the Horsehead and Flame nebulae.")),
        CatalogEntry("alnilam", "Alnilam", "ε Orionis", "star", "Blue Supergiant (B0Ia)", "Orion", 5.6036, -1.2019, 1.69, "~2,000 light-years", null, "~40 M☉", "27,500 K", null, "Known since antiquity", "Central and brightest star of Orion's Belt.", listOf("More distant than its Belt neighbors.")),
        CatalogEntry("mintaka", "Mintaka", "δ Orionis", "star", "Multiple Star (O9.5II)", "Orion", 5.5334, -0.2991, 2.23, "~1,200 light-years", null, "24 M☉", "29,500 K", null, "Known since antiquity", "Westernmost star of Orion's Belt, nearly on the celestial equator.", listOf("Rises almost due east worldwide.")),
        CatalogEntry("saiph", "Saiph", "κ Orionis", "star", "Blue Supergiant (B0.5Ia)", "Orion", 5.7959, -9.6696, 2.09, "650 light-years", null, "15.5 M☉", "26,500 K", null, "Known since antiquity", "Southeastern knee star of Orion.", listOf("Radiates intensely in ultraviolet.")),
        CatalogEntry("vega", "Vega", "α Lyrae", "star", "Main-Sequence (A0Va)", "Lyra", 18.6156, 38.7837, 0.03, "25.04 light-years", "3.28M km", "2.135 M☉", "9,602 K", null, "Known since antiquity", "Blue-white star anchoring the Summer Triangle.", listOf("Spins every ~12.5 hours.")),
        CatalogEntry("arcturus", "Arcturus", "α Boötis", "star", "Red Giant (K1.5III)", "Boötes", 14.2610, 19.1824, -0.05, "36.7 light-years", "35.4M km", "1.08 M☉", "4,286 K", null, "Known since antiquity", "Brightest star in the northern celestial hemisphere.", listOf("Follow the arc of the Big Dipper's handle to find it.")),
        CatalogEntry("capella", "Capella", "α Aurigae", "star", "Quadruple Star", "Auriga", 5.2782, 45.9980, 0.08, "42.9 light-years", null, "2.57 M☉", "4,970 K", "104 days", "Known since antiquity", "Golden quadruple star system in Auriga.", listOf("Sixth-brightest star in the night sky.")),
        CatalogEntry("procyon", "Procyon", "α Canis Minoris", "star", "Binary (F5IV-V + DQZ)", "Canis Minor", 7.6550, 5.2250, 0.34, "11.46 light-years", "2.85M km", "1.499 M☉", "6,530 K", "40.8 yr", "Known since antiquity", "Bright vertex of the Winter Triangle.", listOf("Name means 'before the dog'.")),
        CatalogEntry("altair", "Altair", "α Aquilae", "star", "Main-Sequence (A7V)", "Aquila", 19.8464, 8.8683, 0.76, "16.73 light-years", "2.55M km", "1.79 M☉", "7,550 K", null, "Known since antiquity", "Rapidly spinning star in Aquila.", listOf("First main-sequence star directly imaged.")),
        CatalogEntry("aldebaran", "Aldebaran", "α Tauri", "star", "Red Giant (K5III)", "Taurus", 4.5987, 16.5093, 0.86, "65.3 light-years", "61.4M km", "1.16 M☉", "3,910 K", null, "Known since antiquity", "Fiery Eye of the Bull in Taurus.", listOf("Pioneer 10 travels toward its region of sky.")),
        CatalogEntry("antares", "Antares", "α Scorpii", "star", "Red Supergiant (M1.5Iab)", "Scorpius", 16.4901, -26.4320, 0.96, "550 light-years", "946M km", "~12 M☉", "3,660 K", null, "Known since antiquity", "Glowing red heart of Scorpius.", listOf("Name means 'rival of Mars'.")),
        CatalogEntry("deneb", "Deneb", "α Cygni", "star", "Blue-White Supergiant", "Cygnus", 20.6905, 45.2803, 1.25, "~2,615 light-years", "282M km", "~19 M☉", "8,525 K", null, "Known since antiquity", "Luminous tail star of Cygnus.", listOf("Roughly 200,000× more luminous than the Sun.")),
        CatalogEntry("polaris", "Polaris", "α Ursae Minoris", "star", "Cepheid Triple (F7Ib)", "Ursa Minor", 2.5303, 89.2641, 1.98, "433 light-years", "52M km", "5.4 M☉", "6,015 K", null, "Navigation pole star", "Current North Star, less than 1° from Earth's north celestial pole.", listOf("Altitude closely equals your latitude.")),
        CatalogEntry(
            "m31", "Andromeda Galaxy", "M31 / NGC 224", "galaxy", "Barred Spiral Galaxy",
            "Andromeda", 0.7123, 41.2688, 3.44, "2.537M light-years", null, "~1.5×10¹² M☉", null, null,
            "Abd al-Rahman al-Sufi (964 CE)", "The nearest major spiral galaxy to our Milky Way, visible unaided from dark skies.",
            listOf("Holds ~1 trillion stars.", "Approaching the Milky Way at ~110 km/s."),
            R.drawable.astrava_galaxy_andromeda,
        ),
        CatalogEntry(
            "m42", "Orion Nebula", "M42 / NGC 1976", "nebula", "Diffuse Emission Nebula",
            "Orion", 5.5881, -5.3911, 4.0, "1,344 light-years", "~24 ly span", "~2,000 M☉", "~10,000 K", null,
            "Nicolas-Claude Fabri de Peiresc (1610)", "A bright stellar nursery inside Orion's Sword energized by the Trapezium Cluster.",
            listOf("Contains over 150 imaged protoplanetary disks."),
            R.drawable.astrava_orion_nebula,
        ),
        CatalogEntry(
            "m45", "Pleiades", "M45 (Seven Sisters)", "nebula", "Open Cluster & Reflection Nebula",
            "Taurus", 3.7900, 24.1167, 1.6, "444 light-years", null, "~800 M☉", null, null,
            "Known since prehistory", "One of the brightest nearby open clusters wrapped in faint blue dust.",
            listOf("Contains more than 1,000 gravitationally bound stars."),
        ),
        CatalogEntry(
            "iss", "International Space Station", "ISS (ZARYA) • NORAD 25544", "satellite", "Crewed Orbital Station",
            null, null, null, -3.5, "~408 km LEO", "109 m truss", "~450,000 kg", "−157°C to +121°C", "92.9 min",
            "First module launched Nov 20, 1998", "Humanity's largest modular orbital research station, orbiting ~15.5× daily.",
            listOf("Astronauts witness ~16 sunrises every 24 hours.", "Connect to backend for live CelesTrak SGP4 tracking."),
        ),
    )

    val constellationSegments: List<ConstellationSegment> = listOf(
        ConstellationSegment("Orion", "betelgeuse", "bellatrix"),
        ConstellationSegment("Orion", "betelgeuse", "alnitak"),
        ConstellationSegment("Orion", "bellatrix", "mintaka"),
        ConstellationSegment("Orion", "alnitak", "alnilam"),
        ConstellationSegment("Orion", "alnilam", "mintaka"),
        ConstellationSegment("Orion", "alnitak", "saiph"),
        ConstellationSegment("Orion", "mintaka", "rigel"),
        ConstellationSegment("Orion", "saiph", "rigel"),
        ConstellationSegment("Winter Triangle", "sirius", "betelgeuse"),
        ConstellationSegment("Winter Triangle", "betelgeuse", "procyon"),
        ConstellationSegment("Winter Triangle", "procyon", "sirius"),
        ConstellationSegment("Summer Triangle", "vega", "deneb"),
        ConstellationSegment("Summer Triangle", "deneb", "altair"),
        ConstellationSegment("Summer Triangle", "altair", "vega"),
    )

    fun allSearchable(): List<CatalogEntry> {
        val planetEntries = PlanetData.all.map { p ->
            CatalogEntry(
                id = p.id,
                name = p.name,
                designation = "Planet #${p.orderFromSun}",
                category = "planet",
                subType = p.subType,
                constellation = null,
                raHours = null,
                decDegrees = null,
                magnitude = null,
                distanceLabel = "${"%.1f".format(p.distanceFromSunKm / 1_000_000.0)}M km (from Sun)",
                diameterLabel = "${"%,.0f".format(p.diameterKm)} km",
                massLabel = p.massLabel,
                temperatureLabel = p.temperatureLabel,
                orbitalPeriodLabel = "${"%.1f".format(p.orbitalPeriodDays)} days",
                discoveryInfo = p.discoveryInfo,
                description = p.description,
                facts = p.facts,
                drawableRes = p.drawableRes,
            )
        }
        return planetEntries + deepSkyAndStars
    }
}
