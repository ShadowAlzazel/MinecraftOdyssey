package me.shadowalzazel.mcodyssey

import me.shadowalzazel.mcodyssey.api.RegistryTagManager
import net.kyori.adventure.resource.ResourcePackInfo
import net.kyori.adventure.resource.ResourcePackRequest
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import org.bukkit.entity.Player
import java.net.URI


object OdysseyAssets : RegistryTagManager {

    // Release step: `python tools/build_pack.py <mc version>` in OdysseyResourcePack prints the SHA-1 for HASH.
    // The link points at a commit (or release tag) so the file can never change under this hash.
    // A Dropbox link works too; the hash stays the same.
    private const val ODYSSEY_RESOURCE_PACK_HASH = "10c0c1363c0953c2d8e2972c17f1376fe4bd2e2c"
    private const val ODYSSEY_RESOURCE_PACK_LINK = "https://raw.githubusercontent.com/ShadowAlzazel/OdysseyResourcePack/fb02ed890bc4407872d351d145a6d5d1b8cb732f/odyssey-resource-pack-v26.4.zip"

    private const val VAILCRAFT_RESOURCE_PACK_HASH = "2368f44985eb5c93eb8a33a7fdaebbee9d27c448"
    private const val VAILCRAFT_RESOURCE_PACK_LINK = "https://www.dropbox.com/scl/fi/lyjdqmgpgpya84brop36z/vailcraft-resourece-pack-v26.2.zip?rlkey=qndn6b1hl2sfzyuevpgvcgrvq&st=lgx0om56&dl=1"

    internal fun resourcePackHandler(
        player: Player
    ) {
        val odysseyPrompt = Component.text("Please allow Odyssey to download a server side resource pack!", TextColor.color(255, 170, 0))
        val odysseyPackURI = URI.create(ODYSSEY_RESOURCE_PACK_LINK)
        val odysseyPackInfoBuilder = ResourcePackInfo.resourcePackInfo().apply {
            uri(odysseyPackURI)
            hash(ODYSSEY_RESOURCE_PACK_HASH)
        }
        val vailcraftPackURI = URI.create(VAILCRAFT_RESOURCE_PACK_LINK)
        val vailcraftPackInfoBuilder = ResourcePackInfo.resourcePackInfo().apply {
            uri(vailcraftPackURI)
            hash(VAILCRAFT_RESOURCE_PACK_HASH)
        }

        val requestBuilder = ResourcePackRequest.resourcePackRequest().apply {
            packs(odysseyPackInfoBuilder, vailcraftPackInfoBuilder)
            prompt(odysseyPrompt)
            replace(false)
            required(true)
        }

        player.sendResourcePacks(requestBuilder)
    }

}