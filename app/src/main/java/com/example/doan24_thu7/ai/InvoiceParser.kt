package com.example.doan24_thu7.ai

/** Conservative extraction: missing data stays blank, all guesses require human review. */
object InvoiceParser {
    private val datePattern = Regex("(?<!\\d)(\\d{1,2})[/.\\-](\\d{1,2})[/.\\-](\\d{4})(?!\\d)")
    private val phonePattern = Regex("(?:\\+84|0)[0-9 .-]{8,15}")

    fun parse(raw: String, source: String = "OCR trên thiết bị"): OcrDraft {
        val lines = java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFC).lines().map(String::trim).filter(String::isNotBlank)
        val warnings = mutableListOf<String>()
        fun labeled(vararg labels: String): String? {
            for (line in lines) for (label in labels) {
                val match = Regex("^"+Regex.escape(label)+"(?:\\s*[:：|\\-]\\s*|\\s+)(.+)$")
                    .find(normalizeText(line)) ?: continue
                // NFC makes Vietnamese accent removal length-preserving.
                return line.substring(match.groups[1]!!.range.first).trim()
            }
            return null
        }
        val name = labeled("khach hang", "ten khach", "ho ten", "nguoi mua", "khach") ?: ""
        val phoneLine = lines.firstOrNull { normalizeText(it).contains(Regex("sdt|dien thoai|phone")) }
        val phone = phoneLine?.let { phonePattern.find(it)?.value }?.replace(Regex("[ .-]"), "") ?: ""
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
        val items = lines.mapNotNull { line ->
            if(Regex("^(tong|thanh tien|da tra|tra truoc|da thanh toan|con no|khach|ten khach|ho ten|sdt|dien thoai|han |ngay |hen tra)").containsMatchIn(normalizeText(line))) return@mapNotNull null
            var parts = line.split(Regex("\\s*[|;]\\s*|\\t+|\\s{2,}")).map(String::trim).filter(String::isNotBlank)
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
            DraftLine(parts[0], quantity.toString(), price.toString())
        }.toMutableList()
        if (name.isBlank()) warnings += "Chưa xác định tên khách; chọn đúng hồ sơ trước khi tạo đơn."
        if (phone.isBlank()) warnings += "Chưa đọc được số điện thoại."
        if (due.isBlank()) warnings += "Chưa có hạn trả hợp lệ đủ ngày/tháng/năm; cần nhập lại."
        if (prepaid == null) warnings += "Chưa đọc được tiền đã trả; kiểm tra trước khi xác nhận."
        if (items.isEmpty() && total != null && total > 0) {
            items += DraftLine("Khoản nợ từ chứng từ (kiểm tra lại)", "1", total.toString())
            warnings += "Không tách được từng mặt hàng; tạm dùng tổng chứng từ làm một dòng."
        }
        if (items.isEmpty()) warnings += "Chưa có mặt hàng/số tiền hợp lệ."
        val sum = items.sumOf { (it.quantity.toLongOrNull() ?: 0) * (MoneyInput.parse(it.unitPrice) ?: 0) }
        if (total != null && total != sum) warnings += "Tổng chứng từ không bằng tổng các mặt hàng; đối chiếu ảnh gốc."
        if (prepaid != null && total != null && prepaid > total) warnings += "Tiền đã trả lớn hơn tổng chứng từ."
        if (raw.isBlank()) warnings += "Không nhận diện được văn bản; thử ảnh rõ nét hơn."
        return OcrDraft(raw, name, phone, due, items, total, prepaid, warnings.distinct(), source)
    }
}
