package com.example.data.catalog

enum class SkinRarity(
    val key: String,
    val displayName: String,
    val frameAsset: String,
    val duplicateCoins: Long,
) {
    COMUM("comum", "Comum", "ui/frames/frame_rarity_comum.png", 90L),
    INCOMUM("incomum", "Incomum", "ui/frames/frame_rarity_incomum.png", 180L),
    RARA("rara", "Rara", "ui/frames/frame_rarity_rara.png", 350L),
    EPICA("epica", "Épica", "ui/frames/frame_rarity_epica.png", 700L),
    LENDARIA("lendaria", "Lendária", "ui/frames/frame_rarity_lendaria.png", 1500L),
}

enum class AcquisitionSource(val label: String) {
    STARTER("Inicial"),
    STORE("Loja"),
    ROULETTE("Roleta"),
    LEVEL("Nível"),
    ACHIEVEMENT("Conquista"),
}

data class SkinDefinition(
    val id: String,
    val slug: String,
    val name: String,
    val rarity: SkinRarity,
    val description: String,
    val acquisition: AcquisitionSource,
    val storePriceCoins: Long?,
    val requiredLevel: Int? = null,
) {
    val pedraAssetPath: String
        get() = "skins/${rarity.key}/${id}_${slug}_${rarity.key}_pedra.png"

    val damaAssetPath: String
        get() = "skins/${rarity.key}/${id}_${slug}_${rarity.key}_dama.png"
}

data class RouletteTier(
    val id: String,
    val label: String,
    val weight: Int,
    val probabilityPercent: String,
    val description: String,
)

data class MedalDefinition(
    val id: String,
    val title: String,
    val description: String,
    val iconAsset: String,
    val targetCount: Long,
)

data class StoreOffer(
    val offerId: String,
    val title: String,
    val description: String,
    val skinId: String,
    val priceCoins: Long,
    val badge: String? = null,
)

object RoyalCatalog {

    val defaultAvatars = listOf(
        "avatars/default/avatar_01_cavaleiro.png",
        "avatars/default/avatar_02_dama_real.png",
        "avatars/default/avatar_03_mestre_madeira.png",
        "avatars/default/avatar_04_erudito.png",
    )

    val starterSkinIds = setOf("skin_01", "skin_02")

    fun xpForNextLevel(level: Long): Long = 200L + (level.coerceAtLeast(1L) - 1L) * 120L

    val medals: List<MedalDefinition> = listOf(
        MedalDefinition("medal_first_win", "Primeira Vitória", "Vença sua primeira partida oficial.", "ui/medals/medal_primeira_vitoria.png", 1L),
        MedalDefinition("medal_strategist", "Estrategista", "Alcance 10 vitórias no Royal Checkers.", "ui/medals/medal_estrategista.png", 10L),
        MedalDefinition("medal_veteran", "Veterano do Salão", "Complete 50 partidas oficiais.", "ui/medals/medal_veterano.png", 50L),
        MedalDefinition("medal_collector", "Colecionador", "Desbloqueie 10 skins diferentes no Cofre.", "ui/medals/medal_colecionador.png", 10L),
        MedalDefinition("medal_legend", "Lenda Real", "Alcance o nível 25 de prestígio.", "ui/medals/medal_lenda_real.png", 25L),
    )

    val rouletteTiers: List<RouletteTier> = listOf(
        RouletteTier("coins_small", "Bolsa Pequena (100 Moedas)", 320, "32,0%", "Retorno parcial em moedas virtuais."),
        RouletteTier("coins_medium", "Bolsa Média (250 Moedas)", 180, "18,0%", "Reembolsa o valor integral do giro."),
        RouletteTier("skin_comum", "Skin Comum", 250, "25,0%", "Repetida converte em 90 moedas."),
        RouletteTier("skin_incomum", "Skin Incomum", 140, "14,0%", "Repetida converte em 180 moedas."),
        RouletteTier("skin_rara", "Skin Rara", 75, "7,5%", "Repetida converte em 350 moedas."),
        RouletteTier("skin_epica", "Skin Épica", 28, "2,8%", "Repetida converte em 700 moedas."),
        RouletteTier("skin_lendaria", "Skin Lendária", 7, "0,7%", "Repetida converte em 1500 moedas."),
    )

    val skins: List<SkinDefinition> = listOf(
        // 15 Comuns
        SkinDefinition("skin_01", "mogno_classico", "Mogno Clássico", SkinRarity.COMUM, "Madeira mogno escura tradicional de torneio.", AcquisitionSource.STARTER, null),
        SkinDefinition("skin_02", "marfim_tradicional", "Marfim Tradicional", SkinRarity.COMUM, "Peça clara em tom creme fosco clássico.", AcquisitionSource.STARTER, null),
        SkinDefinition("skin_03", "carvalho_antigo", "Carvalho Antigo", SkinRarity.COMUM, "Madeira carvalho clara com veios naturais.", AcquisitionSource.STORE, 150L),
        SkinDefinition("skin_04", "nogueira_polida", "Nogueira Polida", SkinRarity.COMUM, "Madeira castanha escura envernizada.", AcquisitionSource.STORE, 150L),
        SkinDefinition("skin_05", "pinho_dourado", "Pinho Dourado", SkinRarity.COMUM, "Tom amarelado clássico de tabuleiros tradicionais.", AcquisitionSource.LEVEL, 150L, requiredLevel = 2),
        SkinDefinition("skin_06", "ebano_fosco", "Ébano Fosco", SkinRarity.COMUM, "Madeira preta acetinada minimalista.", AcquisitionSource.STORE, 180L),
        SkinDefinition("skin_07", "terracota_salao", "Terracota de Salão", SkinRarity.COMUM, "Argila queimada avermelhada com borda lisa.", AcquisitionSource.STORE, 180L),
        SkinDefinition("skin_08", "ardosia_cinzenta", "Ardósia Cinzenta", SkinRarity.COMUM, "Pedra cinza escura fosca de salão.", AcquisitionSource.STORE, 200L),
        SkinDefinition("skin_09", "cedro_aromatico", "Cedro Aromático", SkinRarity.COMUM, "Madeira avermelhada clara com anéis simples.", AcquisitionSource.LEVEL, 200L, requiredLevel = 3),
        SkinDefinition("skin_10", "areia_deserto", "Areia do Deserto", SkinRarity.COMUM, "Arenito bege texturizado com acabamento suave.", AcquisitionSource.STORE, 200L),
        SkinDefinition("skin_11", "cerejeira_escura", "Cerejeira Escura", SkinRarity.COMUM, "Madeira vinho suave envernizada.", AcquisitionSource.STORE, 220L),
        SkinDefinition("skin_12", "bambu_torneado", "Bambu Torneado", SkinRarity.COMUM, "Fibra amarelada com ranhuras sutis.", AcquisitionSource.STORE, 220L),
        SkinDefinition("skin_13", "grafite_classico", "Grafite Clássico", SkinRarity.COMUM, "Cinza metálico discreto e elegante.", AcquisitionSource.STORE, 220L),
        SkinDefinition("skin_14", "osso_antigo", "Osso Antigo", SkinRarity.COMUM, "Branco envelhecido com pátina bege.", AcquisitionSource.LEVEL, 250L, requiredLevel = 4),
        SkinDefinition("skin_15", "azeitona_rustica", "Azeitona Rústica", SkinRarity.COMUM, "Madeira verde-oliva opaca tradicional.", AcquisitionSource.STORE, 250L),

        // 12 Incomuns
        SkinDefinition("skin_16", "bronze_envelhecido", "Bronze Envelhecido", SkinRarity.INCOMUM, "Metal bronze escovado com pátina escura.", AcquisitionSource.STORE, 400L),
        SkinDefinition("skin_17", "latao_biblioteca", "Latão de Biblioteca", SkinRarity.INCOMUM, "Latão dourado fosco com aro duplo.", AcquisitionSource.LEVEL, 400L, requiredLevel = 6),
        SkinDefinition("skin_18", "cobre_martelado", "Cobre Martelado", SkinRarity.INCOMUM, "Textura quente em cobre artesanal.", AcquisitionSource.STORE, 420L),
        SkinDefinition("skin_19", "marmore_bege", "Mármore Bege", SkinRarity.INCOMUM, "Pedra creme com veios dourados leves.", AcquisitionSource.STORE, 450L),
        SkinDefinition("skin_20", "granito_noturno", "Granito Noturno", SkinRarity.INCOMUM, "Pedra escura pontilhada de quartzo.", AcquisitionSource.STORE, 450L),
        SkinDefinition("skin_21", "jacaranda_real", "Jacarandá Real", SkinRarity.INCOMUM, "Madeira nobre escura com filete de latão.", AcquisitionSource.ACHIEVEMENT, 480L),
        SkinDefinition("skin_22", "porcelana_imperial", "Porcelana Imperial", SkinRarity.INCOMUM, "Branco vitrificado com aro azul-marinho.", AcquisitionSource.STORE, 480L),
        SkinDefinition("skin_23", "ferro_forjado", "Ferro Forjado", SkinRarity.INCOMUM, "Aço escurecido de acabamento clássico.", AcquisitionSource.STORE, 500L),
        SkinDefinition("skin_24", "ambar_opaco", "Âmbar Opaco", SkinRarity.INCOMUM, "Resina dourada translúcida acetinada.", AcquisitionSource.LEVEL, 500L, requiredLevel = 8),
        SkinDefinition("skin_25", "bordo_flamejado", "Bordo Flamejado", SkinRarity.INCOMUM, "Madeira clara com ondas douradas naturais.", AcquisitionSource.STORE, 520L),
        SkinDefinition("skin_26", "basalto_vulcanico", "Basalto Vulcânico", SkinRarity.INCOMUM, "Pedra preta porosa com aro em cobre.", AcquisitionSource.STORE, 520L),
        SkinDefinition("skin_27", "couro_encadernado", "Couro Encadernado", SkinRarity.INCOMUM, "Inspirada em livros antigos costurados em ouro.", AcquisitionSource.ACHIEVEMENT, null),

        // 10 Raras
        SkinDefinition("skin_28", "prata_esterlina", "Prata Esterlina", SkinRarity.RARA, "Prata polida com brasão central gravado.", AcquisitionSource.STORE, 850L),
        SkinDefinition("skin_29", "marmore_nero_portoro", "Mármore Nero Portoro", SkinRarity.RARA, "Mármore preto italiano com veios de ouro.", AcquisitionSource.LEVEL, 900L, requiredLevel = 12),
        SkinDefinition("skin_30", "marmore_carrara", "Mármore Carrara", SkinRarity.RARA, "Mármore branco nobre com aro dourado.", AcquisitionSource.STORE, 900L),
        SkinDefinition("skin_31", "ambar_baltico", "Âmbar Báltico", SkinRarity.RARA, "Âmbar cristalino com núcleo luminoso quente.", AcquisitionSource.ROULETTE, 950L),
        SkinDefinition("skin_32", "malaquita_verde", "Malaquita Verde", SkinRarity.RARA, "Mineral verde listado com moldura de latão.", AcquisitionSource.STORE, 950L),
        SkinDefinition("skin_33", "olho_de_tigre", "Olho de Tigre", SkinRarity.RARA, "Pedra marrom-dourada com reflexo sedoso.", AcquisitionSource.LEVEL, null, requiredLevel = 15),
        SkinDefinition("skin_34", "onix_entalhado", "Ônix Entalhado", SkinRarity.RARA, "Pedra negra espelhada com anéis prateados.", AcquisitionSource.STORE, 1000L),
        SkinDefinition("skin_35", "aco_damasco", "Aço Damasco", SkinRarity.RARA, "Lâminas onduladas em aço escurecido e prata.", AcquisitionSource.ACHIEVEMENT, null),
        SkinDefinition("skin_36", "madreperola_antiga", "Madrepérola Antiga", SkinRarity.RARA, "Iridescência suave em tom creme perolado.", AcquisitionSource.STORE, 1050L),
        SkinDefinition("skin_37", "cornalina_escarlate", "Cornalina Escarlate", SkinRarity.RARA, "Gema vermelho-âmbar com aro de bronze dourado.", AcquisitionSource.STORE, 1100L),

        // 8 Épicas
        SkinDefinition("skin_38", "lapis_lazuli_real", "Lápis-Lazúli Real", SkinRarity.EPICA, "Azul ultramarino profundo com pó de ouro.", AcquisitionSource.STORE, 1800L),
        SkinDefinition("skin_39", "ebano_filigrana", "Ébano e Filigrana", SkinRarity.EPICA, "Madeira negra com arabescos dourados.", AcquisitionSource.LEVEL, 1900L, requiredLevel = 20),
        SkinDefinition("skin_40", "obsidiana_dourada", "Obsidiana Dourada", SkinRarity.EPICA, "Vidro vulcânico negro com veios de ouro líquido.", AcquisitionSource.ROULETTE, 2000L),
        SkinDefinition("skin_41", "jade_imperial", "Jade Imperial", SkinRarity.EPICA, "Jade verde translúcido com emblema clássico.", AcquisitionSource.STORE, 2000L),
        SkinDefinition("skin_42", "rubi_salao", "Rubi de Salão", SkinRarity.EPICA, "Pedra rubi escura lapidada em moldura de ouro velho.", AcquisitionSource.ACHIEVEMENT, null),
        SkinDefinition("skin_43", "ametista_erudita", "Ametista Erudita", SkinRarity.EPICA, "Cristal roxo real com aro de prata antiga.", AcquisitionSource.STORE, 2100L),
        SkinDefinition("skin_44", "relogio_bolso", "Relógio de Bolso", SkinRarity.EPICA, "Engrenagens em latão sob vidro âmbar antigo.", AcquisitionSource.LEVEL, null, requiredLevel = 25),
        SkinDefinition("skin_45", "turquesa_persa", "Turquesa Persa", SkinRarity.EPICA, "Azul-turquesa com incrustações em ouro antigo.", AcquisitionSource.STORE, 2200L),

        // 5 Lendárias
        SkinDefinition("skin_46", "ouro_soberano", "Ouro do Soberano", SkinRarity.LENDARIA, "Ouro maciço envelhecido com coroa gravada em relevo profundo.", AcquisitionSource.ROULETTE, null),
        SkinDefinition("skin_47", "safira_coroa", "Safira da Coroa", SkinRarity.LENDARIA, "Safira azul-real facetada em berço de platina e ouro.", AcquisitionSource.STORE, 4000L),
        SkinDefinition("skin_48", "esmeralda_regia", "Esmeralda Régia", SkinRarity.LENDARIA, "Esmeralda luminosa envolta em filigrana barroca dourada.", AcquisitionSource.ROULETTE, null),
        SkinDefinition("skin_49", "sol_biblioteca", "Sol da Biblioteca", SkinRarity.LENDARIA, "Cristal âmbar radiante com anéis astrológicos em ouro.", AcquisitionSource.STORE, 4500L),
        SkinDefinition("skin_50", "diamante_negro_real", "Diamante Negro Real", SkinRarity.LENDARIA, "Diamante negro lapidado com borda de ouro imperial.", AcquisitionSource.LEVEL, null, requiredLevel = 50),
    )

    fun findSkin(skinId: String): SkinDefinition =
        skins.firstOrNull { it.id == skinId } ?: skins.first()

    val featuredStoreOffers: List<StoreOffer> = skins
        .filter { it.storePriceCoins != null }
        .sortedBy { it.storePriceCoins }
        .map { skin ->
            StoreOffer(
                offerId = "offer_${skin.id}",
                title = skin.name,
                description = skin.description,
                skinId = skin.id,
                priceCoins = skin.storePriceCoins!!,
                badge = when (skin.rarity) {
                    SkinRarity.LENDARIA -> "LENDÁRIA"
                    SkinRarity.EPICA -> "ÉPICA"
                    SkinRarity.RARA -> "DESTAQUE"
                    else -> null
                },
            )
        }
}
