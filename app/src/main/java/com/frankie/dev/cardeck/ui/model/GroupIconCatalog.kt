// SPDX-License-Identifier: GPL-3.0-only

package com.frankie.dev.cardeck.ui.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Blender
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CoffeeMaker
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricalServices
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flatware
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.Iron
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Microwave
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Plumbing
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TabletMac
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.frankie.dev.cardeck.data.CardGroupEntity

data class GroupIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object GroupIconCatalog {

    /**
     * Ícono vectorial personalizado de cuchillo de cocina/chef en proporción 24×24 Material Rounded.
     */
    private val KnifeIcon: ImageVector by lazy {
        ImageVector.Builder(
            name = "CardeckKnife",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                // Punta superior derecha de la hoja -> lomo recto -> guarda -> mango redondeado -> filo curvo
                moveTo(20.15f, 3.05f)
                curveTo(19.75f, 2.65f, 19.10f, 2.70f, 18.70f, 3.10f)
                lineTo(9.85f, 11.95f)
                lineTo(3.85f, 17.95f)
                curveTo(3.25f, 18.55f, 3.25f, 19.50f, 3.85f, 20.10f)
                curveTo(4.45f, 20.70f, 5.40f, 20.70f, 6.00f, 20.10f)
                lineTo(11.35f, 14.75f)
                lineTo(12.40f, 15.80f)
                curveTo(12.85f, 16.25f, 13.60f, 16.25f, 14.05f, 15.80f)
                curveTo(17.95f, 12.60f, 20.60f, 7.80f, 20.45f, 3.80f)
                curveTo(20.43f, 3.50f, 20.33f, 3.23f, 20.15f, 3.05f)
                close()
            }
        }.build()
    }

    val options: List<GroupIconOption> = listOf(
        // General y negocios
        GroupIconOption("work", "Trabajo", Icons.Rounded.Work),
        GroupIconOption("business", "Empresas", Icons.Rounded.Business),
        GroupIconOption("clients", "Clientes", Icons.Rounded.Groups),
        GroupIconOption("personal", "Personal", Icons.Rounded.Person),
        GroupIconOption("star", "VIP", Icons.Rounded.Star),
        GroupIconOption("favorite", "Favoritos", Icons.Rounded.Favorite),
        GroupIconOption("store", "Proveedores", Icons.Rounded.Storefront),
        GroupIconOption("shop", "Comercio", Icons.Rounded.ShoppingBag),
        GroupIconOption("badge", "Networking", Icons.Rounded.Badge),
        // Hogar, cocina y electrodomésticos
        GroupIconOption("home", "Casa", Icons.Rounded.Home),
        GroupIconOption("knife", "Cuchillo", KnifeIcon),
        GroupIconOption("blender", "Licuadora", Icons.Rounded.Blender),
        GroupIconOption("kitchen", "Electrodomésticos", Icons.Rounded.Kitchen),
        GroupIconOption("microwave", "Microondas", Icons.Rounded.Microwave),
        GroupIconOption("coffee_maker", "Cafetera", Icons.Rounded.CoffeeMaker),
        GroupIconOption("laundry", "Lavadora", Icons.Rounded.LocalLaundryService),
        GroupIconOption("iron", "Plancha", Icons.Rounded.Iron),
        GroupIconOption("ac_unit", "Clima / A/C", Icons.Rounded.AcUnit),
        GroupIconOption("flatware", "Cubiertos / Cocina", Icons.Rounded.Flatware),
        GroupIconOption("chair", "Muebles", Icons.Rounded.Chair),
        GroupIconOption("bed", "Dormitorio", Icons.Rounded.Bed),
        GroupIconOption("lightbulb", "Iluminación", Icons.Rounded.Lightbulb),
        GroupIconOption("plumbing", "Gasfitería", Icons.Rounded.Plumbing),
        GroupIconOption("cleaning", "Limpieza", Icons.Rounded.CleaningServices),
        // Tecnología, computadoras y dispositivos
        GroupIconOption("computer", "Computadoras", Icons.Rounded.Computer),
        GroupIconOption("desktop", "PC / Monitor", Icons.Rounded.DesktopWindows),
        GroupIconOption("laptop", "Laptops", Icons.Rounded.LaptopMac),
        GroupIconOption("smartphone", "Celulares", Icons.Rounded.Smartphone),
        GroupIconOption("tablet", "Tablets", Icons.Rounded.TabletMac),
        GroupIconOption("print", "Impresoras", Icons.Rounded.Print),
        GroupIconOption("devices", "Dispositivos", Icons.Rounded.Devices),
        GroupIconOption("memory", "Hardware", Icons.Rounded.Memory),
        GroupIconOption("router", "Redes / Wi-Fi", Icons.Rounded.Router),
        GroupIconOption("storage", "Servidores", Icons.Rounded.Storage),
        GroupIconOption("code", "Software", Icons.Rounded.Code),
        GroupIconOption("headphones", "Audio", Icons.Rounded.Headphones),
        GroupIconOption("tv", "Pantallas / TV", Icons.Rounded.Tv),
        GroupIconOption("watch", "Accesorios", Icons.Rounded.Watch),
        GroupIconOption("camera", "Fotografía", Icons.Rounded.PhotoCamera),
        GroupIconOption("gaming", "Gaming", Icons.Rounded.SportsEsports),
        // Servicios técnicos y rubros
        GroupIconOption("tools", "Servicios", Icons.Rounded.Build),
        GroupIconOption("handyman", "Soporte técnico", Icons.Rounded.Handyman),
        GroupIconOption("electrical", "Electricidad", Icons.Rounded.ElectricalServices),
        GroupIconOption("support", "Atención", Icons.Rounded.SupportAgent),
        GroupIconOption("shipping", "Envíos", Icons.Rounded.LocalShipping),
        GroupIconOption("car", "Automotriz", Icons.Rounded.DirectionsCar),
        GroupIconOption("design", "Diseño", Icons.Rounded.Palette),
        GroupIconOption("finance", "Finanzas", Icons.Rounded.AccountBalance),
        GroupIconOption("legal", "Legal", Icons.Rounded.Gavel),
        GroupIconOption("health", "Salud", Icons.Rounded.LocalHospital),
        GroupIconOption("pharmacy", "Farmacia", Icons.Rounded.LocalPharmacy),
        GroupIconOption("fitness", "Gimnasio", Icons.Rounded.FitnessCenter),
        GroupIconOption("realestate", "Inmobiliaria", Icons.Rounded.HomeWork),
        GroupIconOption("architecture", "Arquitectura", Icons.Rounded.Architecture),
        GroupIconOption("marketing", "Marketing", Icons.Rounded.Campaign),
        GroupIconOption("events", "Eventos", Icons.Rounded.Event),
        GroupIconOption("travel", "Viajes", Icons.Rounded.Flight),
        GroupIconOption("food", "Gastronomía", Icons.Rounded.Restaurant),
        GroupIconOption("cafe", "Cafetería", Icons.Rounded.LocalCafe),
        GroupIconOption("bakery", "Panadería", Icons.Rounded.BakeryDining),
        GroupIconOption("education", "Educación", Icons.Rounded.School),
        GroupIconOption("music", "Música", Icons.Rounded.MusicNote),
        GroupIconOption("pets", "Mascotas", Icons.Rounded.Pets)
    )

    val accentColors: List<String> = listOf(
        "#14B8A6", // Teal
        "#38BDF8", // Sky
        "#6366F1", // Indigo
        "#A855F7", // Purple
        "#EC4899", // Pink
        "#F43F5E", // Rose
        "#F97316", // Orange
        "#EAB308", // Amber
        "#22C55E", // Emerald
        "#64748B"  // Slate
    )

    fun iconFor(key: String): ImageVector {
        if (key == CardGroupEntity.UNCATEGORIZED_ICON_KEY) {
            return Icons.Rounded.FolderOff
        }
        return options.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.Work
    }

    fun parseColor(hex: String, fallback: Color = Color(0xFF14B8A6)): Color = runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}
