package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun daysAgoIso(days: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, -days)
    return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(cal.time)
}

private fun daysFromNowDate(days: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, days)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

fun createEmptyBranchDatabase(
    branchId: String,
    branchLabel: String,
    shopName: String,
    address: String,
    phone: String,
    trn: String,
    webhookUrl: String,
    ownerName: String = "Owner",
    ownerPin: String = "1234",
    orderBillPrefix: String = "K-",
    orderStartNumber: Int = 1001,
    posBillPrefix: String = "R-",
    posStartNumber: Int = 1
): AtelierDatabase {
    val safeLabel = branchLabel.trim().ifBlank { "Branch" }
    val safeShop = shopName.trim().ifBlank { safeLabel }
    val initials = safeShop.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "OW" }
    return AtelierDatabase(
        settings = ShopSettings(
            name = safeShop,
            nameAr = "",
            trn = trn.trim(),
            phone = phone.trim(),
            address = address.trim(),
            orderBillPrefix = orderBillPrefix.trim().ifBlank { "K-" },
            nextOrderNumber = orderStartNumber.coerceAtLeast(1),
            posBillPrefix = posBillPrefix.trim().ifBlank { "R-" },
            nextRetailBillNumber = posStartNumber.coerceAtLeast(1),
            webhookUrl = webhookUrl.trim().ifBlank { AtelierConstants.DEFAULT_WEBHOOK_URL },
            autoWebhookBackup = true,
            logoBase64 = "",
            branchId = branchId,
            branchLabel = safeLabel,
            fabricPrices = AtelierConstants.DEFAULT_FABRIC_PRICES
        ),
        activeStaffId = "st1",
        staff = listOf(
            StaffMember("st1", ownerName.ifBlank { "Owner" }, "owner", "Atelier Owner", ownerPin.ifBlank { "1234" }, initials)
        ),
        tailors = emptyList(),
        categories = listOf(
            Category("cat-kandoora", "Bespoke Models", "#0F172A"),
            Category("cat-ready", "Ready Kandoora", "#1D4ED8"),
            Category("cat-ghutra", "Ghutra & Shemagh", "#9A742E"),
            Category("cat-acc", "Accessories & Oud", "#7C3AED")
        ),
        products = emptyList(),
        orders = emptyList(),
        retailSales = emptyList(),
        expenses = emptyList(),
        callLogs = emptyList(),
        cashSessions = emptyList(),
        fabricOptions = AtelierConstants.DEFAULT_FABRICS,
        innerClothOptions = AtelierConstants.DEFAULT_INNER_CLOTHS,
        workTagOptions = AtelierConstants.DEFAULT_WORK_TAGS,
        pocketOptions = AtelierConstants.DEFAULT_POCKETS
    )
}

fun createSeedDatabase(): AtelierDatabase {
    return AtelierDatabase(
        settings = ShopSettings(fabricPrices = AtelierConstants.DEFAULT_FABRIC_PRICES),
        activeStaffId = "st1",
        staff = listOf(
            StaffMember("st1", "Rashid Al Mansoori", "owner", "Atelier Owner", "1234", "RM"),
            StaffMember("st2", "Faisal Kareem", "manager", "Floor Manager", "2222", "FK"),
            StaffMember("st3", "Nabeel Hassan", "stylist", "Shop Staff (Entry Only)", "3333", "NH"),
            StaffMember("st4", "Master Raheem", "tailor", "Tailor (Assigned Only)", "4444", "TR", "Master Raheem (معلم رحيم)"),
            StaffMember("st5", "Master Saleem", "tailor", "Tailor (Assigned Only)", "5555", "TS", "Master Saleem (معلم سليم)")
        ),
        tailors = listOf(
            TailorMaster("tl1", "Master Raheem (معلم رحيم)", "Emirati & Tarboosha", listOf("arabic"), 55.0, true),
            TailorMaster("tl2", "Master Saleem (معلم سليم)", "Saudi & Kuwaiti Collar", listOf("kuwaiti"), 60.0, true),
            TailorMaster("tl3", "Master Farooq (معلم فاروق)", "Omani Hand-Embroidery", listOf("arabic"), 75.0, true),
            TailorMaster("tl4", "Master Anwar (معلم أنور)", "Arabic & Kuwaiti Master", listOf("arabic", "kuwaiti"), 80.0, true)
        ),
        categories = listOf(
            Category("cat-kandoora", "Bespoke Models", "#0F172A"),
            Category("cat-ready", "Ready Kandoora", "#1D4ED8"),
            Category("cat-ghutra", "Ghutra & Shemagh", "#9A742E"),
            Category("cat-agal", "Agal & Caps", "#475569"),
            Category("cat-bisht", "Bisht", "#059669"),
            Category("cat-acc", "Cufflinks & Oud", "#7C3AED")
        ),
        products = listOf(
            ProductItem("p1", "KDR-EM-01", "890200101", "Royal Emirati Toyobo White", "cat-kandoora", "bespoke_template", "Emirati (UAE)", "Japanese Toyobo (Super 100)", 420.0, 170.0, 30, "emirati_white", "Classic collarless Emirati cut with silk tarboosha and crisp Toyobo drape."),
            ProductItem("p2", "KDR-SA-02", "890200102", "Najd Saudi Sand Thobe", "cat-kandoora", "bespoke_template", "Saudi", "Shikibo 100% Cotton", 460.0, 195.0, 22, "saudi_sand", "Structured upright 2-button collar, hidden zip placket, and tailored barrel cuffs."),
            ProductItem("p3", "KDR-OM-03", "890200103", "Muscat Heritage Omani", "cat-kandoora", "bespoke_template", "Omani", "Sumitex Cool Linen", 540.0, 230.0, 15, "emirati_white", "Hand-embroidered Omani curved neckline with braided side farkha tassel."),
            ProductItem("p4", "RDY-EM-10", "890200201", "Ready Emirati Kandoora (White 58)", "cat-ready", "retail", "Emirati (UAE)", "Korean Silk-Touch", 290.0, 135.0, 14, "emirati_white", "Ready-to-wear classic white Emirati kandoora with detachable tarboosha."),
            ProductItem("p5", "RDY-SA-12", "890200202", "Ready Saudi Thobe (Sand 56)", "cat-ready", "retail", "Saudi", "Semiramis Classic", 320.0, 150.0, 9, "saudi_sand", "Ready-to-wear tailored sand thobe with double-button collar."),
            ProductItem("p6", "GHT-SW-01", "890200301", "Swiss Voile White Ghutra", "cat-ghutra", "retail", price = 185.0, costPrice = 80.0, stock = 28, imageKey = "accessories_bisht", description = "Fine Swiss cotton white ghutra, size 58 / 60."),
            ProductItem("p7", "SHM-RD-02", "890200302", "Classic Red Shemagh (Cotton)", "cat-ghutra", "retail", price = 240.0, costPrice = 110.0, stock = 19, imageKey = "accessories_bisht", description = "Crisp traditional weave red & white shemagh."),
            ProductItem("p8", "AGL-BLK-01", "890200401", "Braided Black Wool Agal", "cat-agal", "retail", price = 140.0, costPrice = 55.0, stock = 24, imageKey = "accessories_bisht", description = "Handmade Gulf braided black wool agal with double cord tail."),
            ProductItem("p9", "BST-NVY-01", "890200501", "Ceremonial Navy Zari Bisht", "cat-bisht", "retail", price = 1450.0, costPrice = 680.0, stock = 6, imageKey = "accessories_bisht", description = "Lightweight wool-blend ceremonial bisht with burnished gold zari border."),
            ProductItem("p10", "ACC-CFL-01", "890200601", "Gold & Onyx Cufflinks Set", "cat-acc", "retail", price = 210.0, costPrice = 90.0, stock = 12, imageKey = "accessories_bisht", description = "Paired luxury cufflinks for French-cuff Saudi & Kuwaiti thobes."),
            ProductItem("p11", "ACC-OUD-02", "890200602", "Majlis Cambodian Oud (12ml)", "cat-acc", "retail", price = 380.0, costPrice = 165.0, stock = 10, imageKey = "accessories_bisht", description = "Aged Cambodian oud oil presented in crystal flacon."),
            ProductItem("p12", "RDY-WZR-01", "890200603", "Premium Cotton Wizar (White)", "cat-ready", "retail", price = 65.0, costPrice = 28.0, stock = 40, imageKey = "accessories_bisht", description = "Breathable Emirati under-garment cotton wizar."),
            ProductItem(
                id = "fab-riyala-01",
                sku = "FAB-RYL-01",
                barcode = "890200701",
                name = "Riyala Japanese Cloth Roll",
                categoryId = "cat-kandoora",
                kind = "fabric",
                fabric = "Riyala (ريالة)",
                price = 180.0,
                costPrice = 95.0,
                stock = 16,
                imageKey = "emirati_white",
                description = "Premium Riyala thobe fabric. Select any color roll variant with its own meters & cloth width.",
                isFabricMeters = true,
                stockMeters = 59.5,
                bespokeRate = 800.0,
                perPieceMeters = 3.5,
                variants = listOf(
                    FabricVariant("fv-ryl-1", "1", "Pure White", "#FFFFFF", 28.0, orderRate = 800.0, perPieceMeters = 3.5, widthLabel = "58\" Wide"),
                    FabricVariant("fv-ryl-2", "2", "Warm Cream", "#EFE6D2", 17.5, orderRate = 800.0, perPieceMeters = 3.5, widthLabel = "58\" Wide"),
                    FabricVariant("fv-ryl-3", "3", "Sand Beige", "#D8C3A5", 14.0, orderRate = 850.0, perPieceMeters = 3.75, widthLabel = "56\" Special")
                )
            )
        ),
        orders = listOf(
            BespokeOrder(
                id = "ord-1001",
                invoiceNo = "K-1001",
                customerName = "Sheikh Hamdan Al Falasi",
                customerPhone = "050 412 8890",
                staffName = "Rashid Al Mansoori",
                createdAtIso = daysAgoIso(2),
                deliveryDate = daysFromNowDate(3),
                subtotal = 840.0,
                totalAmount = 840.0,
                vatAmount = 40.0,
                advancePaid = 400.0,
                advancePaymentMode = PaymentModes.CARD,
                status = OrderStatuses.IN_STITCHING,
                items = listOf(
                    BespokeKandooraItemWithMeasurements(
                        spec = BespokeKandooraItem(
                            id = "it-1",
                            modelNumber = "KDR-EM-01",
                            barcode = "890200101",
                            selectedModelLabel = "Royal Emirati Toyobo White",
                            style = "Emirati (UAE)",
                            collarType = "Collarless Round (Emirati)",
                            placketType = "Hidden Snap (Tich)",
                            sleeveCuffType = "Open Straight (Emirati)",
                            tarbooshaType = "Long Hanging (Emirati)",
                            tarbooshaModelNumber = "3",
                            tarbooshaNote = "Matching silk ivory tassel",
                            finishStyle = "Sada (سادة)",
                            measurementSystem = "Arabic (عربي)",
                            emiratiWorks = listOf("Tarboosha (طربوشة)", "Tawthoon (تاوتون)"),
                            fabric = "Japanese Toyobo (Super 100)",
                            fabricColorName = "Pure White",
                            fabricColorHex = "#FFFFFF",
                            fabricColorNumber = "1",
                            price = 420.0,
                            assignedTailor = "Master Raheem (معلم رحيم)",
                            tailorPieceRate = 22.0,
                            quantity = 2,
                            notes = "Keep shoulder seam sharp and light pressing around tarboosha loop.",
                            drawingNotes = "Standard 13\" placket with concealed tich snaps.",
                            workTags = listOf("Tarboosha", "Heavy Pressing"),
                            sketchGuide = "EMIRATI_FRONT",
                            imageKey = "emirati_white",
                            itemStatus = OrderStatuses.IN_STITCHING
                        ),
                        measurements = KandooraMeasurements(
                            length = "59", shoulder = "19", chest = "24", waist = "23", hip = "25",
                            bottomFlare = "31", sleeve = "25", armhole = "10.5", elbow = "8.5",
                            cuff = "5.5", neck = "17", placketLength = "13"
                        )
                    )
                )
            ),
            BespokeOrder(
                id = "ord-1002",
                invoiceNo = "K-1002",
                customerName = "Tariq Al Suwaidi",
                customerPhone = "055 771 3342",
                staffName = "Nabeel Hassan",
                createdAtIso = daysAgoIso(1),
                deliveryDate = daysFromNowDate(1),
                subtotal = 460.0,
                totalAmount = 460.0,
                vatAmount = 21.9,
                advancePaid = 200.0,
                advancePaymentMode = PaymentModes.CASH,
                status = OrderStatuses.IN_CUTTING,
                isUrgent = true,
                items = listOf(
                    BespokeKandooraItemWithMeasurements(
                        spec = BespokeKandooraItem(
                            id = "it-2",
                            modelNumber = "KDR-SA-02",
                            barcode = "890200102",
                            selectedModelLabel = "Najd Saudi Sand Thobe",
                            style = "Saudi",
                            collarType = "Upright 2-Button (Saudi)",
                            placketType = "Hidden Zip",
                            sleeveCuffType = "French Cuff (Cufflinks)",
                            tarbooshaType = "None (Clean Placket)",
                            finishStyle = "Bath (باث)",
                            measurementSystem = "Kuwaiti (كويتي)",
                            emiratiBuildMode = "Button Only (أزرار)",
                            chestPocketModel = "Kuwaiti V-Point (سبعة)",
                            penPocket = "Yes (جيب قلم)",
                            mobilePocket = "2 Side (جهتين)",
                            pleatType = "Front & Back (أمام وخلف)",
                            pockets = listOf("Hidden Side Pockets (جيب جنب مخفي)", "Inner Coin / Pen Pocket (جيب داخلي صغير)"),
                            stitchingType = "Double Stitch (Heavy)",
                            fit = "Tailored Slim",
                            fabric = "Shikibo 100% Cotton",
                            fabricColorName = "Sand Beige",
                            fabricColorHex = "#D8C3A5",
                            fabricColorNumber = "3",
                            price = 460.0,
                            assignedTailor = "Master Saleem (معلم سليم)",
                            tailorPieceRate = 29.0,
                            quantity = 1,
                            notes = "Client needs stiff fused collar and double cufflink slot.",
                            drawingNotes = "2-button upright collar height 4.5cm.",
                            workTags = listOf("Urgent", "Cufflinks Slot"),
                            sketchGuide = "SAUDI_COLLAR",
                            imageKey = "saudi_sand",
                            itemStatus = OrderStatuses.IN_CUTTING
                        ),
                        measurements = KandooraMeasurements(
                            length = "57.5", shoulder = "18", chest = "22", waist = "20.5", hip = "23",
                            bottomFlare = "29", sleeve = "24", armhole = "9.5", elbow = "7.5",
                            cuff = "5.25", neck = "16", placketLength = "12.5",
                            sarwalLength = "39", sarwalWaist = "34", sarwalHip = "40", sarwalBottom = "15",
                            extraMeasurements = listOf(CustomMeasurementEntry("xm1", "Collar Height", "4.5 cm"))
                        )
                    )
                )
            ),
            BespokeOrder(
                id = "ord-1003",
                invoiceNo = "K-1003",
                customerName = "Salim Al Balushi",
                customerPhone = "052 908 1120",
                staffName = "Faisal Kareem",
                createdAtIso = daysAgoIso(10),
                deliveryDate = daysAgoIso(2).take(10),
                subtotal = 540.0,
                discountType = "fixed",
                discountValue = 40.0,
                discountAmount = 40.0,
                totalAmount = 500.0,
                vatAmount = 23.81,
                advancePaid = 250.0,
                advancePaymentMode = PaymentModes.BANK_TRANSFER,
                status = OrderStatuses.READY,
                items = listOf(
                    BespokeKandooraItemWithMeasurements(
                        spec = BespokeKandooraItem(
                            id = "it-3",
                            modelNumber = "KDR-OM-03",
                            barcode = "890200103",
                            selectedModelLabel = "Muscat Heritage Omani",
                            style = "Omani",
                            collarType = "Omani Embroidered Neck",
                            collarShape = "Round (دائري)",
                            placketType = "Single Loop Closure",
                            tarbooshaType = "Short Side Farkha (Omani)",
                            tarbooshaModelNumber = "1",
                            tarbooshaNote = "Gold-tan braided farkha",
                            mobilePocket = "1 Side - Left (يسار)",
                            pockets = listOf("Hidden Side Pockets (جيب جنب مخفي)", "Wide Kuwaiti Side Pocket (جيب كويتي واسع)"),
                            stitchingType = "Silk Thread Embroidery",
                            fit = "Relaxed Comfort",
                            fabric = "Sumitex Cool Linen",
                            fabricColorName = "Warm Cream",
                            fabricColorHex = "#EFE6D2",
                            fabricColorNumber = "2",
                            fabricMeters = "3.75m",
                            price = 540.0,
                            assignedTailor = "Master Farooq (معلم فاروق)",
                            tailorPieceRate = 22.0,
                            quantity = 1,
                            notes = "Traditional curved Omani embroidery in champagne gold thread.",
                            drawingNotes = "Embroider around neck and front curve.",
                            workTags = listOf("Tathrees", "Silk Embroidery", "Tarboosha"),
                            sketchGuide = "OMANI_NECK",
                            imageKey = "emirati_white",
                            itemStatus = "Ready"
                        ),
                        measurements = KandooraMeasurements(
                            length = "56", shoulder = "17.5", chest = "22.5", waist = "21.5", hip = "23.5",
                            bottomFlare = "30", sleeve = "23.5", armhole = "9.75", elbow = "7.75",
                            cuff = "5.5", neck = "16.5", placketLength = "11"
                        )
                    )
                )
            ),
            BespokeOrder(
                id = "ord-1004",
                invoiceNo = "K-1004",
                customerName = "Sheikh Hamdan Al Falasi",
                customerPhone = "050 412 8890",
                staffName = "Rashid Al Mansoori",
                createdAtIso = daysAgoIso(18),
                deliveryDate = daysAgoIso(12).take(10),
                deliveredAtIso = daysAgoIso(11),
                subtotal = 980.0,
                totalAmount = 980.0,
                vatAmount = 46.67,
                advancePaid = 500.0,
                advancePaymentMode = PaymentModes.CARD,
                balancePaid = 480.0,
                balancePaymentMode = PaymentModes.CASH,
                status = OrderStatuses.DELIVERED,
                items = listOf(
                    BespokeKandooraItemWithMeasurements(
                        spec = BespokeKandooraItem(
                            id = "it-4",
                            modelNumber = "KDR-EM-01",
                            barcode = "890200101",
                            selectedModelLabel = "Winter Wool Emirati",
                            style = "Emirati (UAE)",
                            collarType = "Collarless Round (Emirati)",
                            placketType = "Hidden Snap (Tich)",
                            tarbooshaType = "Long Hanging (Emirati)",
                            tarbooshaModelNumber = "5",
                            tarbooshaNote = "Navy braided tarboosha",
                            emiratiButtonType = "Dori Button (عروة / خيط)",
                            emiratiBuildMode = "Stitching Only (خياطة)",
                            emiratiWorks = listOf("Tarboosha (طربوشة)", "Mutharraqoon (مطرقون)"),
                            pockets = listOf("Hidden Side Pockets (جيب جنب مخفي)", "Right Mobile Pocket (جيب جوال يمين)"),
                            stitchingType = "Hand-Stitch Edge (Tathrees)",
                            fabric = "Italian Wool Blend (Winter)",
                            fabricColorName = "Royal Navy",
                            fabricColorHex = "#1E2A44",
                            fabricColorNumber = "7",
                            price = 490.0,
                            assignedTailor = "Master Anwar (معلم أنور)",
                            tailorPieceRate = 22.0,
                            quantity = 2,
                            notes = "Collected and very satisfied with collarless finish.",
                            workTags = listOf("Tathrees", "Tarboosha"),
                            sketchGuide = "EMIRATI_FRONT",
                            imageKey = "emirati_white",
                            itemStatus = "Ready"
                        ),
                        measurements = KandooraMeasurements(
                            length = "59", shoulder = "19", chest = "24", waist = "23", hip = "25",
                            bottomFlare = "31", sleeve = "25", armhole = "10.5", elbow = "8.5",
                            cuff = "5.5", neck = "17", placketLength = "13"
                        )
                    )
                )
            )
        ),
        retailSales = listOf(
            RetailSale(
                id = "ret-501", billNo = "R-501", customerName = "Khalifa Al Ketbi", customerPhone = "056 320 4419",
                staffName = "Faisal Kareem", dateIso = daysAgoIso(1),
                items = listOf(
                    RetailCartLine("p6", "GHT-SW-01", "Swiss Voile White Ghutra", 185.0, 2),
                    RetailCartLine("p8", "AGL-BLK-01", "Braided Black Wool Agal", 140.0, 1)
                ),
                subtotal = 510.0, totalAmount = 510.0, vatAmount = 24.29,
                paymentMode = PaymentModes.CARD, cardAmount = 510.0
            ),
            RetailSale(
                id = "ret-502", billNo = "R-502", customerName = "Walk-in Client", customerPhone = "",
                staffName = "Rashid Al Mansoori", dateIso = daysAgoIso(0),
                items = listOf(
                    RetailCartLine("p9", "BST-NVY-01", "Ceremonial Navy Zari Bisht", 1450.0, 1),
                    RetailCartLine("p11", "ACC-OUD-02", "Majlis Cambodian Oud (12ml)", 380.0, 1)
                ),
                subtotal = 1830.0, discountType = "fixed", discountValue = 80.0, discountAmount = 80.0,
                totalAmount = 1750.0, vatAmount = 83.33,
                paymentMode = PaymentModes.SPLIT, cashAmount = 500.0, cardAmount = 1250.0, cashTendered = 500.0
            )
        ),
        expenses = listOf(
            ExpenseRecord("exp-1", "Toyobo White Fabric Roll (25m)", "Fabric Rolls", 1680.0, true, 80.0, PaymentModes.BANK_TRANSFER, "Al Ain Textiles wholesale invoice #AT-908", "Rashid Al Mansoori", daysAgoIso(4).take(10)),
            ExpenseRecord("exp-2", "Silk Tarboosha Tassels & Snaps Pack", "Tarboosha & Trims", 315.0, true, 15.0, PaymentModes.CASH, "White, cream, sand & navy braided cords", "Faisal Kareem", daysAgoIso(2).take(10))
        ),
        callLogs = listOf(
            CallLogRecord("cl-1", "Salim Al Balushi", "052 908 1120", "K-1003", "Faisal Kareem", "2 days ago · 04:15 PM", "WhatsApp", "Sent ready-for-pickup reminder for Omani kandoora.")
        ),
        cashSessions = listOf(
            CashSessionRecord("cs-1", daysAgoIso(0).take(10), "Rashid Al Mansoori", "Opening", 1500.0, "Morning register float", "Today · 09:30 AM")
        ),
        fabricOptions = AtelierConstants.DEFAULT_FABRICS,
        innerClothOptions = AtelierConstants.DEFAULT_INNER_CLOTHS,
        workTagOptions = AtelierConstants.DEFAULT_WORK_TAGS,
        pocketOptions = AtelierConstants.DEFAULT_POCKETS
    )
}

fun nowIso(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
fun todayDateStr(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
fun defaultDeliveryDateStr(daysAhead: Int = 5): String = daysFromNowDate(daysAhead)
fun displayTimestamp(): String = SimpleDateFormat("dd MMM · hh:mm a", Locale.US).format(Date())
