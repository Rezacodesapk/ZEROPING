package com.zeroping.vpn.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier

enum class Section(val title: String) {
    SPEED("تست سرعت"), USAGE("آمار مصرف"), SECURITY("امنیت"), APPS("تونل برنامه‌ها"),
    PROFILES("پروفایل‌ها"), PLANS("اشتراک و پلن‌ها"), SUPPORT("پشتیبانی"),
    SETTINGS("تنظیمات"), LOGS("گزارش")
}

@Composable
fun MoreScreen(onOpen: (Section) -> Unit, modifier: Modifier) = Page("بیشتر", modifier) {
    Section.entries.forEach { Info(it.title, "") { onOpen(it) } }
}

@Composable
fun SectionScreen(section: Section, onBack: () -> Unit, modifier: Modifier) =
    Page(section.title, modifier) {
        TextButton(onBack) { Text("بازگشت") }
        when (section) {
            Section.SPEED -> {
                Choice("مسیر تست", listOf("با VPN", "بدون VPN"))
                Info("دانلود و آپلود", "تست واقعی هنوز وصل نشده")
                Info("پینگ و Jitter", "—")
            }
            Section.USAGE -> {
                Choice("بازه", listOf("امروز", "۷ روز", "۳۰ روز"))
                Info("کل ترافیک", "0 GB")
                Info("مدت اتصال", "00:00:00")
            }
            Section.SECURITY -> {
                Toggle("Kill Switch", true)
                Toggle("DNS امن", true)
                Toggle("جلوگیری از نشت DNS", true)
                Toggle("محافظت IPv6")
                Toggle("اتصال خودکار")
                Toggle("اتصال مجدد خودکار", true)
            }
            Section.APPS -> {
                Choice("حالت", listOf("فقط انتخابی‌ها", "همه به‌جز انتخابی‌ها"))
                listOf("Telegram", "Instagram", "WhatsApp", "Browser").forEach { Toggle(it) }
            }
            Section.PROFILES -> Choice("پروفایل فعال", listOf("عمومی", "گیمینگ", "حریم خصوصی"))
            Section.PLANS -> {
                Info("رایگان", "مکان‌های محدود، سرعت استاندارد")
                Info("حرفه‌ای", "مکان‌های ویژه، مسیرهای بهینه")
                Info("نامحدود", "همه مکان‌ها و امکانات")
            }
            Section.SUPPORT -> {
                var message by rememberSaveable { mutableStateOf("") }
                Info("وصل نمیشه؟", "اینترنت، سرور و مجوز VPN رو بررسی کن.")
                Info("آیدی پشتیبانی", "zx_VIPVPN_pv@")
                OutlinedTextField(message, { message = it }, label = { Text("شرح مشکل") })
                Text("ارسال تیکت هنوز وصل نشده.")
            }
            Section.SETTINGS -> {
                Choice("زبان (ترجمه بعداً)", listOf("فارسی", "English", "Türkçe", "Русский"))
                Choice("رنگ اصلی (بعداً)", listOf("یاقوتی", "قرمز", "طلایی"))
                Choice("DNS", listOf("خودکار", "1.1.1.1", "8.8.8.8"))
                Choice("به‌روزرسانی اشتراک", listOf("خودکار", "دستی"))
                Choice("اندازهٔ نوشته", listOf("معمولی", "بزرگ"))
                Toggle("اعلان وضعیت اتصال", true)
                Info("نسخه", "1.0.0")
            }
            Section.LOGS -> Info("برنامه", "هنوز رویدادی ثبت نشده")
        }
    }

@Composable
fun MoreScreens(modifier: Modifier = Modifier) {
    var section by remember { mutableStateOf<Section?>(null) }
    if (section == null) {
        MoreScreen(onOpen = { section = it }, modifier = modifier)
    } else {
        SectionScreen(section = section!!, onBack = { section = null }, modifier = modifier)
    }
}
