package com.example.doan24_thu7.ai

/** Conservative extraction: missing data stays blank, all guesses require human review. */
object InvoiceParser {
    private val datePattern = Regex("(?<!\\d)(\\d{1,2})[/.\\-](\\d{1,2})[/.\\-](\\d{4})(?!\\d)")
    private val phonePattern = Regex("(?:\\+84|0)[0-9 .-]{8,15}")

    fun parse(raw: String, source: String = "OCR trên thiết bị"): OcrDraft {
        val lines = java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFC).lines().map(String::trim).filter(String::isNotBlank)
        val warnings = mutableListOf<String>()
        val buyerStart=lines.indexOfFirst { normalizeText(it).matches(Regex("^(ten khach hang|khach hang|ten khach|ho va ten nguoi mua hang|ho ten nguoi mua hang|ho ten nguoi mua|nguoi mua hang|nguoi mua|khach)(?:[:：| -].*)?$")) }
        val identityLines=if(buyerStart>=0) lines.drop(buyerStart).takeWhile { !normalizeText(it).contains(Regex("ten hang.*(sl|so luong)|stt.*(don gia|ten hang)")) } else lines

        fun labeled(vararg labels: String): String? {
            for (line in identityLines) for (label in labels) {
                val match = Regex("^"+Regex.escape(label)+"(?:\\s*[:：|\\-]\\s*|\\s+)(.+)$")
                    .find(normalizeText(line)) ?: continue
                // NFC makes Vietnamese accent removal length-preserving.
                return line.substring(match.groups[1]!!.range.first).trim()
            }
            return null
        }
        val name = labeled("ten khach hang", "khach hang", "ten khach", "ho va ten nguoi mua hang", "ho ten nguoi mua hang", "ho ten nguoi mua", "ho ten", "nguoi mua hang", "nguoi mua", "khach") ?: ""
        val phones=identityLines.filter { normalizeText(it).contains(Regex("sdt|dien thoai|phone|tel")) }
            .flatMap { phonePattern.findAll(it).map { m -> normalizePhone(m.value) }.toList() }.filter { it.length in 9..12 }.distinct()
        val phone=phones.singleOrNull().orEmpty()
        if(phones.size>1) warnings += "Có nhiều SĐT trong phần khách hàng; cần chọn/nhập SĐT chính xác."
        val dueLine = lines.firstOrNull { normalizeText(it).contains(Regex("han tra|han thanh toan|hen tra|den han")) }
        val due = dueLine?.let { datePattern.find(it) }?.let {
            "%02d/%02d/%s".format(java.util.Locale.ROOT, it.groupValues[1].toInt(), it.groupValues[2].toInt(), it.groupValues[3])
        }?.takeIf { DebtDates.parse(it) != null } ?: ""
        fun moneyLine(vararg labels: String): Long? {
            val line = lines.firstOrNull { l -> labels.any { normalizeText(l).startsWith(it) } } ?: return null
            val amountText = line.substringAfter(':', "").ifBlank {
                Regex("\\d[\\d., ]*(?:trieu|tr|nghin|ngan|k)?", RegexOption.IGNORE_CASE).find(line)?.value ?: ""
            }
            return MoneyInput.parse(amountText)
        }
        val total = moneyLine("tong tien", "tong cong", "thanh tien", "tong:")
        val prepaid = moneyLine("da tra", "tra truoc", "da thanh toan")
        fun cells(line:String)=line.split(Regex("\\s*[|;]\\s*|\\t+|\\s{2,}")).map(String::trim)
        val header=lines.map(::cells).firstOrNull { row -> row.any { normalizeText(it).contains(Regex("ten hang|ten san pham|hang hoa")) } && row.any { normalizeText(it).matches(Regex("sl|so luong")) } }
        val nameColumn=header?.indexOfFirst { normalizeText(it).contains(Regex("ten hang|ten san pham|hang hoa")) } ?: -1
        val qtyColumn=header?.indexOfFirst { normalizeText(it).matches(Regex("sl|so luong")) } ?: -1
        val priceColumn=header?.indexOfFirst { normalizeText(it).contains(Regex("don gia|gia ban")) } ?: -1
        val consumed = mutableSetOf<String>()
        val evidence=mutableListOf<String>()
        val items = lines.mapNotNull { line ->
            if(Regex("^(tong|thanh tien|da tra|tra truoc|da thanh toan|con no|khach|ten khach|ho ten|sdt|dien thoai|han |ngay |hen tra)").containsMatchIn(normalizeText(line))) return@mapNotNull null
            var parts = line.split(Regex("\\s*[|;]\\s*|\\t+|\\s{2,}")).map(String::trim)
            if(parts.size>=5 && parts.first().isBlank() && parts.last().isBlank()) parts=parts.drop(1).dropLast(1)
            if(header!=null && parts.size!=header.size) {
                // Only strip explicitly recognized extra STT/unit cells. Never shift missing cells.
                if(parts.firstOrNull()?.matches(Regex("\\d+[.)]?"))==true && normalizeText(header.first())!="stt") parts=parts.drop(1)
                val explicitUnits=setOf("bao","kg","tan","cai","vien","thung","hop","chai","m","m2","m3","lit","bo","cuon")
                if(parts.size>header.size && parts.size>1 && normalizeText(parts[1]) in explicitUnits) parts=listOf(parts[0])+parts.drop(2)
                if(parts.size!=header.size) return@mapNotNull null
            }
            if(header!=null && parts.size==header.size && nameColumn>=0 && qtyColumn>=0 && priceColumn>=0) {
                if(parts[qtyColumn].toIntOrNull()==null) return@mapNotNull null
                val totalColumn=header.indexOfFirst { normalizeText(it).contains("thanh tien") }
                parts=listOf(parts[nameColumn],parts[qtyColumn],parts[priceColumn])+(if(totalColumn>=0)listOf(parts[totalColumn]) else emptyList())
            }
            if(parts.size>=4 && parts.first().matches(Regex("\\d+[.)]?"))) parts=parts.drop(1)
            val units=setOf("bao","kg","tan","cai","vien","thung","hop","chai","m","m2","m3","lit","bo","cuon")
            if(parts.size>=4 && normalizeText(parts[1]) in units) parts=listOf(parts[0])+parts.drop(2)
            if(parts.size==1) {
                val plain=Regex("^(.+?)\\s+(\\d{1,6})\\s+(\\d[\\d.,]*)(?:\\s+(\\d[\\d.,]*))?(?:\\s*(?:đ|d|VND))?$",RegexOption.IGNORE_CASE).matchEntire(line)
                    ?: return@mapNotNull null
                parts=plain.groupValues.drop(1).filter(String::isNotBlank)
            }
            if (parts.size !in 3..4) return@mapNotNull null
            val quantity = parts[1].toIntOrNull() ?: return@mapNotNull null
            val price = MoneyInput.parse(parts[2]) ?: return@mapNotNull null
            if (quantity !in 1..100000 || parts[0].none(Char::isLetter) || price <= 0 || price>MoneyInput.MAX/quantity) return@mapNotNull null
            if (parts.size == 4 && MoneyInput.parse(parts[3]) != quantity * price) warnings += "Thành tiền dòng '${parts[0]}' không khớp số lượng × đơn giá."
            consumed += line; evidence += line
            DraftLine(parts[0], quantity.toString(), price.toString())
        }.toMutableList()
        if (name.isBlank()) warnings += "Chưa xác định tên khách; chọn đúng hồ sơ trước khi tạo đơn."
        if (phone.isBlank()) warnings += "Chưa đọc được số điện thoại."
        if (due.isBlank()) warnings += "Chưa có hạn trả hợp lệ đủ ngày/tháng/năm; cần nhập lại."
        if (prepaid == null) warnings += "Chưa đọc được tiền đã trả; kiểm tra trước khi xác nhận."
        if (items.isEmpty()) warnings += "Chưa có mặt hàng/số tiền hợp lệ."
        val sum = items.sumOf { (it.quantity.toLongOrNull() ?: 0) * (MoneyInput.parse(it.unitPrice) ?: 0) }
        if (total != null && total != sum) warnings += "Tổng chứng từ không bằng tổng các mặt hàng; đối chiếu ảnh gốc."
        if (prepaid != null && total != null && prepaid > total) warnings += "Tiền đã trả lớn hơn tổng chứng từ."
        if (raw.isBlank()) warnings += "Không nhận diện được văn bản; thử ảnh rõ nét hơn."
        val unresolved=lines.mapIndexedNotNull { index,line ->
            if(line !in consumed && !(header!=null && cells(line)==header) && !isDocumentLine(line)) "[Dòng ${index+1}] $line" else null
        }
        if(unresolved.isNotEmpty()) warnings += "${unresolved.size} dòng chưa được tách: cần xử lý từng dòng, không tự bỏ qua."
        return OcrDraft(raw, name, phone, due, items, total, prepaid, warnings.distinct(), source,
            address=labeled("dia chi khach hang", "dia chi", "address").orEmpty(),
            company=labeled("cong ty", "don vi mua hang", "don vi mua").orEmpty(),
            taxCode=labeled("ma so thue", "mst").orEmpty(),email=labeled("email").orEmpty(),unresolvedLines=unresolved,itemEvidence=evidence)
    }
    /** Only known labels/headers are context. An unclear numeric row remains a review task. */
    private fun isDocumentLine(line:String):Boolean {
        val normalized=normalizeText(line)
        val cells=normalized.split(Regex("\\s*[|;]\\s*|\\t+|\\s{2,}")).map(String::trim)
        val heading=Regex("stt|ma hang|ten hang|mat hang|ten san pham|hang hoa|sl|so luong|don gia|ddn gia|gia ban|thanh tien|thanh tin|dvt|don vi")
        if(normalized.none(Char::isDigit) && cells.size>=2 && cells.count { heading.matches(it) }>=2 && cells.all { it.isBlank() || heading.matches(it) }) return true
        if(Regex("^(cua hang|ca hang|sieu thi|shop)\\s*[:：]").containsMatchIn(normalized)) return true
        val labels="hoa don|chi dung de thu|ten khach hang|ho va ten nguoi mua hang|khach hang|ten khach|ho ten|nguoi mua|khach|sdt|dien thoai|phone|han tra|han thanh toan|hen tra|den han|ngay|tong tien|tong cong|tong|thanh tien|da tra|tra truoc|da thanh toan|dia chi|address|cong ty|don vi mua|ma so thue|mst|email"
        val known=Regex("^($labels)(?:[:：]|\\s|$)").containsMatchIn(normalized)
        if(!known) return false
        if('|' !in line && ';' !in line) return true
        return Regex("^($labels)\\s*[:：]").containsMatchIn(normalized)
    }

}
