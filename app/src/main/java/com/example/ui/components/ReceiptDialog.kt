package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.example.ui.icons.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.entity.DepotProfile
import com.example.data.entity.Pelanggan
import com.example.data.entity.Transaksi
import com.example.data.entity.TransaksiDetail
import com.example.ui.theme.ToyaBorder
import com.example.ui.theme.ToyaCardDefaults
import com.example.ui.theme.ToyaElevation
import com.example.ui.theme.ToyaIconSize
import com.example.ui.theme.ToyaMonoFontFamily
import com.example.ui.theme.ToyaNumericTypography
import com.example.ui.theme.ToyaRadius
import com.example.ui.theme.ToyaSize
import com.example.ui.theme.toyaColors
import com.example.util.FormatUtils
import com.example.util.KaryawanScopeHelper
import com.example.util.ToyaReceiptHelper
import com.example.viewmodel.ActiveReceiptDialog

private data class ReceiptLineItemUi(
    val name: String,
    val qtyPrice: String,
    val subtotal: String
)

private data class ParsedReceiptUi(
    val subtitle1: String,
    val subtitle2: String,
    val noNota: String? = null,
    val tanggal: String? = null,
    val pelanggan: String? = null,
    val alamat: String? = null,
    val kurir: String? = null,
    val items: List<ReceiptLineItemUi> = emptyList(),
    val totalLabel: String,
    val totalValue: String = "Rp 0",
    val metodeBayar: String? = null,
    val statusNota: String,
    val uangMuka: String? = null,
    val sisaNota: String? = null,
    val sisaKasbon: String? = null
)

private fun extractReceiptUi(context: Context, dialogData: ActiveReceiptDialog): ParsedReceiptUi {
    val lines = dialogData.receiptText.lines().map { it.trim() }
    val parsedSisaKasbon = lines.firstOrNull { it.startsWith("Sisa Kasbon Aktif:") }
        ?.substringAfter("Sisa Kasbon Aktif:")?.trim()
        ?: lines.firstOrNull { it.startsWith("Sisa Kasbon:") }
            ?.substringAfter("Sisa Kasbon:")?.trim()

    val defaultSub1 = context.getString(R.string.receipt_subtitle_sale)
    val defaultSub2 = context.getString(R.string.receipt_tagline)
    val totalBelanjaLabel = context.getString(R.string.receipt_total_belanja)
    val totalBayarLabel = context.getString(R.string.receipt_total_bayar)
    val totalTagihanLabel = context.getString(R.string.receipt_total_tagihan)
    val statusLunasLabel = context.getString(R.string.receipt_status_lunas)
    val statusKasbonLabel = context.getString(R.string.receipt_status_kasbon)

    when (val rawData = dialogData.data) {
        is TransaksiDetail -> {
            val trx = rawData.transaksi
            val cust = rawData.pelanggan
            val kurir = rawData.kurir
            val produkName = rawData.produk?.nama_produk
                ?: context.getString(R.string.receipt_default_product)
            val qtyPrice = "${trx.jumlah} x ${FormatUtils.formatRupiah(trx.harga_satuan)}"
            val totalStr = FormatUtils.formatRupiah(trx.total_harga)
            val cleanAlamat = cust?.alamat?.let { KaryawanScopeHelper.cleanPelangganAlamat(it) }?.takeIf { it.isNotBlank() }
            val isKasbonTx = trx.status.equals("KASBON", ignoreCase = true)
            val isPartialDp = isKasbonTx && trx.uangMuka > 0L
            val displayMetode = when {
                isPartialDp -> context.getString(R.string.receipt_metode_bayar_sebagian)
                isKasbonTx -> context.getString(R.string.receipt_metode_kasbon_full)
                else -> FormatUtils.formatMetodeBayarLabel(trx.metode_bayar)
            }
            return ParsedReceiptUi(
                subtitle1 = defaultSub1,
                subtitle2 = defaultSub2,
                noNota = "#${trx.id}",
                tanggal = FormatUtils.formatDateTimeTable(trx.tanggal),
                pelanggan = cust?.nama ?: context.getString(R.string.receipt_default_customer_umum),
                alamat = cleanAlamat,
                kurir = kurir?.nama?.takeIf { it.isNotBlank() },
                items = listOf(
                    ReceiptLineItemUi(
                        name = produkName,
                        qtyPrice = qtyPrice,
                        subtotal = totalStr
                    )
                ),
                totalLabel = totalBelanjaLabel,
                totalValue = totalStr,
                metodeBayar = displayMetode,
                statusNota = if (isKasbonTx) statusKasbonLabel else statusLunasLabel,
                uangMuka = if (isPartialDp) FormatUtils.formatRupiah(trx.uangMuka.toDouble()) else null,
                sisaNota = if (isPartialDp) FormatUtils.formatRupiah(trx.remainingKasbonAmount()) else null,
                sisaKasbon = parsedSisaKasbon
            )
        }
        is Triple<*, *, *> -> {
            val cust = rawData.first as? Pelanggan
            val nominal = (rawData.second as? Double) ?: 0.0
            val sisa = (rawData.third as? Double) ?: 0.0
            val nominalStr = FormatUtils.formatRupiah(nominal)
            val cleanAlamat = cust?.alamat?.let { KaryawanScopeHelper.cleanPelangganAlamat(it) }?.takeIf { it.isNotBlank() }
            return ParsedReceiptUi(
                subtitle1 = context.getString(R.string.receipt_subtitle_kasbon_pay),
                subtitle2 = defaultSub2,
                tanggal = FormatUtils.formatDateTimeTable(System.currentTimeMillis()),
                pelanggan = cust?.nama ?: context.getString(R.string.receipt_default_customer_pelanggan),
                alamat = cleanAlamat,
                items = listOf(
                    ReceiptLineItemUi(
                        name = context.getString(R.string.kasbon_dialog_title),
                        qtyPrice = "1 x $nominalStr",
                        subtotal = nominalStr
                    )
                ),
                totalLabel = totalBayarLabel,
                totalValue = nominalStr,
                statusNota = if (sisa <= 0.0) statusLunasLabel else statusKasbonLabel,
                sisaKasbon = FormatUtils.formatRupiah(sisa)
            )
        }
        is Pair<*, *> -> {
            val cust = rawData.first as? Pelanggan
            val unpaidList = (rawData.second as? List<*>)?.filterIsInstance<Transaksi>().orEmpty()
            val cleanAlamat = cust?.alamat?.let { KaryawanScopeHelper.cleanPelangganAlamat(it) }?.takeIf { it.isNotBlank() }
            val mappedItems = unpaidList.map { trx ->
                ReceiptLineItemUi(
                    name = context.getString(
                        R.string.receipt_kasbon_bill_item_fmt,
                        trx.id,
                        FormatUtils.formatDateShort(trx.tanggal)
                    ),
                    qtyPrice = "${trx.jumlah} x ${FormatUtils.formatRupiah(trx.harga_satuan)}",
                    subtotal = FormatUtils.formatRupiah(trx.total_harga)
                )
            }
            return ParsedReceiptUi(
                subtitle1 = context.getString(R.string.receipt_subtitle_kasbon_bill),
                subtitle2 = defaultSub2,
                tanggal = FormatUtils.formatDateShort(System.currentTimeMillis()),
                pelanggan = cust?.nama ?: context.getString(R.string.receipt_default_customer_pelanggan),
                alamat = cleanAlamat,
                items = mappedItems,
                totalLabel = totalTagihanLabel,
                totalValue = FormatUtils.formatRupiah(cust?.sisa_kasbon ?: 0.0),
                statusNota = statusKasbonLabel
            )
        }
    }

    var noNota: String? = null
    var tanggal: String? = null
    var pelanggan: String? = null
    var alamat: String? = null
    var kurir: String? = null
    var totalLabel = totalBelanjaLabel
    var totalValue = FormatUtils.formatRupiah(0.0)
    var metodeBayar: String? = null
    var statusNota = statusLunasLabel
    var parsedUangMuka: String? = null
    var parsedSisaNota: String? = null
    val items = mutableListOf<ReceiptLineItemUi>()

    var dashSection = 0
    val itemBuffer = mutableListOf<String>()

    for (line in lines) {
        if (line.isEmpty()) continue
        if (line.all { it == '-' }) {
            dashSection++
            continue
        }
        if (line.all { it == '=' || it == '.' }) continue

        when {
            line.startsWith("No. Nota:") -> noNota = line.substringAfter("No. Nota:").trim()
            line.startsWith("Tgl:") -> tanggal = line.substringAfter("Tgl:").trim()
            line.startsWith("Tgl Cetak:") -> tanggal = line.substringAfter("Tgl Cetak:").trim()
            line.startsWith("Pelanggan:") -> pelanggan = line.substringAfter("Pelanggan:").trim()
            line.startsWith("Alamat:") -> alamat = line.substringAfter("Alamat:").trim()
            line.startsWith("Kurir:") -> kurir = line.substringAfter("Kurir:").trim()
            line.startsWith("TOTAL:") -> {
                totalLabel = totalBelanjaLabel
                totalValue = line.substringAfter("TOTAL:").trim()
            }
            line.startsWith("TOTAL BELANJA:") -> {
                totalLabel = totalBelanjaLabel
                totalValue = line.substringAfter("TOTAL BELANJA:").trim()
            }
            line.startsWith("TOTAL TAGIHAN:") -> {
                totalLabel = totalTagihanLabel
                totalValue = line.substringAfter("TOTAL TAGIHAN:").trim()
            }
            line.startsWith("Nominal Bayar:") -> {
                totalLabel = totalBayarLabel
                totalValue = line.substringAfter("Nominal Bayar:").trim()
            }
            line.startsWith("Metode:") -> {
                val rawMethod = line.substringAfter("Metode:").trim()
                metodeBayar = if (rawMethod.contains("Kasbon", ignoreCase = true) || rawMethod == "-") {
                    rawMethod
                } else {
                    FormatUtils.formatMetodeBayarLabel(rawMethod)
                }
            }
            line.startsWith("Metode Bayar:") -> {
                val rawMethod = line.substringAfter("Metode Bayar:").trim()
                metodeBayar = if (rawMethod.contains("Kasbon", ignoreCase = true) || rawMethod == "-") {
                    rawMethod
                } else {
                    FormatUtils.formatMetodeBayarLabel(rawMethod)
                }
            }
            line.startsWith("Uang Muka:") -> parsedUangMuka = line.substringAfter("Uang Muka:").trim()
            line.startsWith("Sisa Nota:") -> parsedSisaNota = line.substringAfter("Sisa Nota:").trim()
            line.startsWith("Status Nota:") -> statusNota = line.substringAfter("Status Nota:").trim()
            line.startsWith("Status:") -> statusNota = line.substringAfter("Status:").trim()
            dashSection == 1 -> itemBuffer.add(line)
        }
    }

    if (itemBuffer.size >= 2) {
        val name = itemBuffer[0]
        val secondLine = itemBuffer[1]
        val parts = secondLine.split(Regex("\\s{2,}"))
        val qtyPrice = parts.firstOrNull()?.trim() ?: secondLine
        val subtotal = if (parts.size > 1) parts.last().trim() else totalValue
        items.add(ReceiptLineItemUi(name = name, qtyPrice = qtyPrice, subtotal = subtotal))
    }

    return ParsedReceiptUi(
        subtitle1 = defaultSub1,
        subtitle2 = defaultSub2,
        noNota = noNota,
        tanggal = tanggal,
        pelanggan = pelanggan,
        alamat = alamat,
        kurir = kurir,
        items = items,
        totalLabel = totalLabel,
        totalValue = totalValue,
        metodeBayar = metodeBayar,
        statusNota = statusNota,
        uangMuka = parsedUangMuka,
        sisaNota = parsedSisaNota,
        sisaKasbon = parsedSisaKasbon
    )
}

/**
 * Dialog pratinjau nota dan struk transaksi dengan opsi cetak Bluetooth serta bagikan gambar/teks WhatsApp.
 * Secara otomatis menggunakan kop dinamis dari [depotProfile] dan menampilkan pengisian cepat bila nama depot masih kosong.
 */
@Composable
fun ReceiptDialog(
    dialogData: ActiveReceiptDialog,
    depotProfile: DepotProfile = DepotProfile(),
    isOwner: Boolean = false,
    preferredPrinterAddress: String? = null,
    preferredPrinterName: String? = null,
    onQuickSaveDepotProfile: ((String, String, String, (DepotProfile) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var printStatus by remember { mutableStateOf<String?>(null) }
    val parsedReceipt = remember(dialogData, context) { extractReceiptUi(context, dialogData) }
    var pendingQuickAction by remember(dialogData) { mutableStateOf<((String, DepotProfile) -> Unit)?>(null) }
    var pendingBluetoothReceiptText by remember(dialogData) { mutableStateOf<String?>(null) }

    val startBluetoothPrint: (String) -> Unit = { receiptText ->
        ToyaReceiptHelper.printViaBluetooth(
            context = context,
            receiptText = receiptText,
            targetDeviceAddress = preferredPrinterAddress
        ) { status ->
            printStatus = status
        }
    }
    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val textToPrint = pendingBluetoothReceiptText ?: dialogData.receiptText
        pendingBluetoothReceiptText = null
        if (granted) {
            startBluetoothPrint(textToPrint)
        } else {
            printStatus = context.getString(R.string.receipt_bluetooth_denied)
        }
    }
    val launchBluetoothPrint: (String) -> Unit = { receiptText ->
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingBluetoothReceiptText = receiptText
            bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            startBluetoothPrint(receiptText)
        }
    }
    val executeOrPromptQuickFill: ((String, DepotProfile) -> Unit) -> Unit = { action ->
        if (isOwner && !depotProfile.hasConfiguredDepotName() && onQuickSaveDepotProfile != null) {
            pendingQuickAction = action
        } else {
            action(dialogData.receiptText, depotProfile)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(ToyaRadius.xxl),
            color = MaterialTheme.toyaColors.sheetSurface,
            border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = ToyaElevation.none,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 460.dp)
                .heightIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dialogData.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.receipt_preview_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ToyaTopBarIconButton(
                        icon = IconixtoIcons.Linear.Close,
                        contentDescription = stringResource(R.string.action_close),
                        onClick = onDismiss,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        containerColor = MaterialTheme.toyaColors.surfaceContainerLow,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.testTag("btn_close_receipt_dialog")
                    )
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReceiptPreviewCard(
                        receipt = parsedReceipt,
                        depotProfile = depotProfile
                    )

                    printStatus?.let { status ->
                        Surface(
                            shape = RoundedCornerShape(ToyaRadius.lg),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = status,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val printShape = RoundedCornerShape(ToyaRadius.pill)
                    val toyaColors = MaterialTheme.toyaColors
                    val printBrush = remember(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd) {
                        Brush.horizontalGradient(
                            colors = listOf(toyaColors.oceanHeroStart, toyaColors.oceanHeroEnd)
                        )
                    }
                    Button(
                        onClick = {
                            executeOrPromptQuickFill { textToPrint, _ ->
                                launchBluetoothPrint(textToPrint)
                            }
                        },
                        shape = printShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = toyaColors.onHero
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = ToyaElevation.none,
                            pressedElevation = ToyaElevation.none
                        ),
                        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = ToyaSize.touchTarget)
                            .clip(printShape)
                            .background(printBrush)
                            .testTag("btn_print_bluetooth")
                    ) {
                        Icon(
                            imageVector = IconixtoIcons.Linear.Print,
                            contentDescription = null,
                            modifier = Modifier.size(ToyaIconSize.md)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (!preferredPrinterName.isNullOrBlank()) {
                                stringResource(R.string.receipt_btn_print_named, preferredPrinterName)
                            } else {
                                stringResource(R.string.receipt_btn_print)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val useTwoColumnShare = maxWidth >= 290.dp && LocalDensity.current.fontScale < 1.25f
                        val shareHorizontalPad = if (useTwoColumnShare) 10.dp else 16.dp

                        val shareImageButton: @Composable (Modifier) -> Unit = { btnMod ->
                            FilledTonalButton(
                                onClick = {
                                    executeOrPromptQuickFill { textToShare, activeProfile ->
                                        ToyaReceiptHelper.shareReceiptImage(
                                            context = context,
                                            receiptText = textToShare,
                                            phoneNumber = dialogData.customerPhone,
                                            depotName = activeProfile.effectiveDepotName()
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                                contentPadding = PaddingValues(vertical = 10.dp, horizontal = shareHorizontalPad),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.toyaColors.surfaceContainerLow,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = btnMod
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .testTag("btn_share_wa_image")
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.toyaColors.success,
                                    modifier = Modifier.size(ToyaIconSize.md)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.receipt_btn_share_image),
                                    style = if (useTwoColumnShare) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 17.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val shareTextButton: @Composable (Modifier) -> Unit = { btnMod ->
                            FilledTonalButton(
                                onClick = {
                                    executeOrPromptQuickFill { textToShare, activeProfile ->
                                        ToyaReceiptHelper.shareReceiptText(
                                            context = context,
                                            text = textToShare,
                                            phoneNumber = dialogData.customerPhone,
                                            depotName = activeProfile.effectiveDepotName()
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(ToyaRadius.pill),
                                border = BorderStroke(ToyaCardDefaults.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                                contentPadding = PaddingValues(vertical = 10.dp, horizontal = shareHorizontalPad),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.toyaColors.surfaceContainerLow,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = btnMod
                                    .heightIn(min = ToyaSize.touchTarget)
                                    .testTag("btn_share_wa_text")
                            ) {
                                Icon(
                                    imageVector = IconixtoIcons.Linear.Share,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(ToyaIconSize.md)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.receipt_btn_share_text),
                                    style = if (useTwoColumnShare) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 17.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (useTwoColumnShare) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                shareImageButton(Modifier.weight(1f))
                                shareTextButton(Modifier.weight(1f))
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                shareImageButton(Modifier.fillMaxWidth())
                                shareTextButton(Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingQuickAction != null) {
        DepotQuickFillDialog(
            initialProfile = depotProfile,
            onDismiss = { pendingQuickAction = null },
            onSaveAndContinue = { name, addr, phone ->
                val savedAction = pendingQuickAction
                pendingQuickAction = null
                onQuickSaveDepotProfile?.invoke(name, addr, phone) { updated ->
                    val rebuiltText = dialogData.receiptBuilder?.invoke(updated) ?: dialogData.receiptText
                    savedAction?.invoke(rebuiltText, updated)
                }
            },
            onSkip = {
                val skippedAction = pendingQuickAction
                pendingQuickAction = null
                skippedAction?.invoke(dialogData.receiptText, depotProfile)
            }
        )
    }
}

@Composable
private fun ReceiptPreviewCard(
    receipt: ParsedReceiptUi,
    depotProfile: DepotProfile
) {
    val isLunas = receipt.statusNota.contains("LUNAS", ignoreCase = true)
    val toyaColors = MaterialTheme.toyaColors

    Card(
        shape = RoundedCornerShape(ToyaCardDefaults.cornerRadius),
        colors = CardDefaults.cardColors(containerColor = toyaColors.receiptSurface),
        border = BorderStroke(ToyaCardDefaults.borderWidth, toyaColors.receiptDivider),
        elevation = CardDefaults.cardElevation(defaultElevation = ToyaElevation.none),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("receipt_preview_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
                val cleanDepotName = remember(depotProfile.depotName) { depotProfile.effectiveDepotName().uppercase() }
                val cleanAddress = remember(depotProfile.address) { depotProfile.address.trim() }
                val cleanPhone = remember(depotProfile.phoneNumber) { depotProfile.phoneNumber.trim() }
                val cleanFooter = remember(depotProfile.receiptFooter) { depotProfile.receiptFooter.trim() }

                Text(
                    text = cleanDepotName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = toyaColors.receiptOnSurface,
                    textAlign = TextAlign.Center
                )
            if (cleanAddress.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = cleanAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = toyaColors.receiptMuted,
                    textAlign = TextAlign.Center
                )
            }
            if (cleanPhone.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.depot_profile_preview_phone_prefix, cleanPhone),
                    style = MaterialTheme.typography.bodySmall,
                    color = toyaColors.receiptMuted,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = receipt.subtitle1,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = toyaColors.receiptMuted,
                textAlign = TextAlign.Center
            )
            Text(
                text = receipt.subtitle2,
                style = MaterialTheme.typography.bodySmall,
                color = toyaColors.receiptMuted,
                textAlign = TextAlign.Center
            )

            ReceiptDashedDivider(modifier = Modifier.padding(vertical = 14.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (!receipt.noNota.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.receipt_label_no_nota), value = receipt.noNota)
                }
                if (!receipt.tanggal.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.receipt_label_tgl), value = receipt.tanggal)
                }
                if (!receipt.pelanggan.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.receipt_label_pelanggan), value = receipt.pelanggan)
                }
                if (!receipt.alamat.isNullOrBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = stringResource(R.string.receipt_label_alamat),
                            style = MaterialTheme.typography.bodyMedium,
                            color = toyaColors.receiptMuted
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = receipt.alamat,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = toyaColors.receiptOnSurface,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (!receipt.kurir.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.receipt_label_kurir), value = receipt.kurir)
                }
            }

            if (receipt.items.isNotEmpty()) {
                ReceiptDashedDivider(modifier = Modifier.padding(vertical = 14.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    receipt.items.forEach { item ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = toyaColors.receiptOnSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.qtyPrice,
                                    style = ToyaNumericTypography.receiptValue.copy(
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = toyaColors.receiptMuted,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = item.subtotal,
                                    style = ToyaNumericTypography.receiptValue.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = toyaColors.receiptOnSurface,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            ReceiptDashedDivider(modifier = Modifier.padding(vertical = 14.dp))

            Surface(
                shape = RoundedCornerShape(ToyaRadius.sm),
                color = toyaColors.softInputSurface,
                border = BorderStroke(ToyaBorder.thin, toyaColors.receiptDivider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = receipt.totalLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = toyaColors.receiptOnSurface,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = receipt.totalValue,
                        style = ToyaNumericTypography.receiptTotal,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (!receipt.metodeBayar.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.receipt_label_metode), value = receipt.metodeBayar)
                }
                if (!receipt.uangMuka.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.receipt_label_uang_muka), value = receipt.uangMuka)
                }
                if (!receipt.sisaNota.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.receipt_label_sisa_nota), value = receipt.sisaNota)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.receipt_label_status),
                        style = MaterialTheme.typography.bodySmall,
                        color = toyaColors.receiptMuted
                    )
                    Surface(
                        shape = RoundedCornerShape(ToyaRadius.pill),
                        color = if (isLunas) toyaColors.successContainer else MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(
                            ToyaBorder.thin,
                            if (isLunas) {
                                toyaColors.success.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                            }
                        )
                    ) {
                        Text(
                            text = receipt.statusNota,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isLunas) toyaColors.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (!receipt.sisaKasbon.isNullOrBlank()) {
                    ReceiptInfoRow(label = stringResource(R.string.kasbon_remaining_label), value = receipt.sisaKasbon)
                }
            }

            ReceiptDashedDivider(modifier = Modifier.padding(top = 14.dp, bottom = 10.dp))

            Spacer(modifier = Modifier.height(2.dp))

            val footerDisplay = depotProfile.receiptFooter.trim().ifBlank {
                stringResource(R.string.receipt_footer_thanks)
            }
            Text(
                text = footerDisplay,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = toyaColors.receiptMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            if (!depotProfile.isProUser()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = DepotProfile.WATERMARK_TEXT,
                    style = MaterialTheme.typography.labelSmall,
                    color = toyaColors.receiptMuted.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ReceiptDashedDivider(modifier: Modifier = Modifier) {
    val dividerColor = MaterialTheme.toyaColors.receiptDivider
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
    ) {
        val y = size.height / 2f
        drawLine(
            color = dividerColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
        )
    }
}

@Composable
private fun ReceiptInfoRow(
    label: String,
    value: String
) {
    val toyaColors = MaterialTheme.toyaColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = toyaColors.receiptMuted,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = TextStyleOrDefault(value),
            color = toyaColors.receiptOnSurface,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TextStyleOrDefault(value: String) =
    if (value.any { it.isDigit() }) {
        ToyaNumericTypography.receiptValue
    } else {
        MaterialTheme.typography.bodySmall.copy(
            fontFamily = ToyaMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum"
        )
    }
