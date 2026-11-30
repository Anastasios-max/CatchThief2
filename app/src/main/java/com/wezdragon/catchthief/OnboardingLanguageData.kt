package com.wezdragon.catchthief.onboarding

data class LanguageOption(
    val code: String,
    val flag: String,
    val nativeName: String,
    val btnPrev: String,
    val btnNext: String,
    val btnStart: String,
    val btnSkip: String,
    val progressPrefix: String,
    val phases: List<PhaseText>
)

data class PhaseText(
    val tag: String,
    val title: String,
    val subtitle: String
)

object OnboardingLanguageData {

    private val enPhases = listOf(
        PhaseText("STANDBY", "Welcome.\nI am CyberShield", "24/7 Active Guardian & Device Protection"),
        PhaseText("INTRUDER", "Intruder Detection", "Instant capture on wrong PIN, pattern or unauthorized touch"),
        PhaseText("EVIDENCE", "Forensic Evidence", "Silent front-camera photo, timestamp & GPS coordinates"),
        PhaseText("RADAR", "Live GPS Radar", "Real-time tracking & remote location lock on map"),
        PhaseText("ALERT", "Maximum Siren Alert", "Anti-mute alarm triggered even in silent mode"),
        PhaseText("STEALTH", "Stealth Disguise Mode", "Invisible protection & fake shutdown defense"),
        PhaseText("PRIVACY", "100% Local Privacy", "Encrypted vault on your device — zero cloud leaks"),
        PhaseText("SHIELD", "Full Shield Armed", "Your device is locked, monitored & ready")
    )

    private val elPhases = listOf(
        PhaseText("STANDBY", "Καλώς όρισες.\nΕίμαι το CyberShield", "24/7 Ενεργή Φύλαξη & Προστασία Συσκευής"),
        PhaseText("INTRUDER", "Εντοπισμός Εισβολέα", "Άμεση ανίχνευση σε λάθος PIN, μοτίβο ή κίνηση"),
        PhaseText("EVIDENCE", "Καταγραφή Στοιχείων", "Αθόρυβη selfie εισβολέα, ώρα & ακριβές στίγμα"),
        PhaseText("RADAR", "Ζωντανό Ραντάρ GPS", "Εντοπισμός συσκευής σε πραγματικό χρόνο στον χάρτη"),
        PhaseText("ALERT", "Σειρήνα Συναγερμού", "Μέγιστη ένταση ήχου ακόμα και στο αθόρυβο"),
        PhaseText("STEALTH", "Αόρατη Λειτουργία", "Κρυφή προστασία & άμυνα κατά του τερματισμού"),
        PhaseText("PRIVACY", "Απόλυτη Ιδιωτικότητα", "Κρυπτογραφημένα δεδομένα μόνο στη συσκευή σου"),
        PhaseText("SHIELD", "Πλήρης Θωράκιση", "Η ασπίδα ενεργοποιήθηκε — είσαι έτοιμος")
    )

    val all50Languages: List<LanguageOption> = listOf(
        LanguageOption("el", "🇬🇷", "Ελληνικά", "ΠΡΟΗΓΟΥΜΕΝΟ", "ΕΠΟΜΕΝΟ", "ΕΚΚΙΝΗΣΗ", "ΠΑΡΑΛΕΙΨΗ", "Πρόοδος", elPhases),
        LanguageOption("en", "🇺🇸", "English (US)", "PREVIOUS", "NEXT", "START", "SKIP", "Progress", enPhases),
        LanguageOption("en-GB", "🇬🇧", "English (UK)", "PREVIOUS", "NEXT", "START", "SKIP", "Progress", enPhases),
        LanguageOption("de", "🇩🇪", "Deutsch", "ZURÜCK", "WEITER", "STARTEN", "ÜBERSPRINGEN", "Fortschritt", listOf(
            PhaseText("STANDBY", "Willkommen.\nIch bin CyberShield", "24/7 Aktiver Schutz für dein Gerät"),
            PhaseText("INTRUDER", "Eindringling-Erkennung", "Sofortige Auslösung bei falschem PIN oder Muster"),
            PhaseText("EVIDENCE", "Beweissicherung", "Lautloses Frontkamera-Foto, Zeitstempel & GPS"),
            PhaseText("RADAR", "Live-GPS-Radar", "Echtzeit-Ortung auf der Karte"),
            PhaseText("ALERT", "Maximaler Alarm", "Sirene durchbricht selbst den Lautlos-Modus"),
            PhaseText("STEALTH", "Tarnmodus", "Unsichtbarer Schutz & Fake-Shutdown-Abwehr"),
            PhaseText("PRIVACY", "100% Privatsphäre", "Verschlüsselt auf deinem Gerät — ohne Cloud"),
            PhaseText("SHIELD", "Schild Aktiviert", "Dein Gerät ist vollständig geschützt")
        )),
        LanguageOption("fr", "🇫🇷", "Français", "PRÉCÉDENT", "SUIVANT", "DÉMARRER", "PASSER", "Progression", listOf(
            PhaseText("STANDBY", "Bienvenue.\nJe suis CyberShield", "Protection active 24h/24 et 7j/7"),
            PhaseText("INTRUDER", "Détection d'Intrus", "Capture immédiate après code PIN erroné"),
            PhaseText("EVIDENCE", "Preuves Silencieuses", "Photo caméra frontale, heure et position GPS"),
            PhaseText("RADAR", "Radar GPS en Direct", "Localisation en temps réel sur la carte"),
            PhaseText("ALERT", "Sirène Maximale", "Alarme sonore même en mode silencieux"),
            PhaseText("STEALTH", "Mode Furtif", "Protection invisible et faux arrêt"),
            PhaseText("PRIVACY", "Confidentialité 100%", "Données chiffrées localement sur votre appareil"),
            PhaseText("SHIELD", "Bouclier Armé", "Votre appareil est sécurisé et prêt")
        )),
        LanguageOption("es", "🇪🇸", "Español", "ANTERIOR", "SIGUIENTE", "EMPEZAR", "OMITIR", "Progreso", listOf(
            PhaseText("STANDBY", "Bienvenido.\nSoy CyberShield", "Protección activa 24/7 para tu dispositivo"),
            PhaseText("INTRUDER", "Detección de Intrusos", "Captura al instante tras PIN o patrón fallido"),
            PhaseText("EVIDENCE", "Evidencia Forense", "Foto frontal silenciosa, hora y ubicación GPS"),
            PhaseText("RADAR", "Radar GPS en Vivo", "Rastreo en tiempo real en el mapa"),
            PhaseText("ALERT", "Sirena Máxima", "Alarma activa incluso en modo silencio"),
            PhaseText("STEALTH", "Modo Sigilo", "Protección invisible y apagado falso"),
            PhaseText("PRIVACY", "Privacidad 100% Local", "Cifrado en tu teléfono sin subir a la nube"),
            PhaseText("SHIELD", "Escudo Activado", "Tu dispositivo está blindado y listo")
        )),
        LanguageOption("it", "🇮🇹", "Italiano", "INDIETRO", "AVANTI", "INIZIA", "SALTA", "Progresso", enPhases),
        LanguageOption("pt", "🇵🇹", "Português (PT)", "ANTERIOR", "SEGUINTE", "INICIAR", "SALTAR", "Progresso", enPhases),
        LanguageOption("pt-BR", "🇧🇷", "Português (BR)", "ANTERIOR", "PRÓXIMO", "COMEÇAR", "PULAR", "Progresso", enPhases),
        LanguageOption("nl", "🇳🇱", "Nederlands", "VORIGE", "VOLGENDE", "STARTEN", "OVERSLAAN", "Voortgang", enPhases),
        LanguageOption("pl", "🇵🇱", "Polski", "WSTECZ", "DALEJ", "START", "POMIŃ", "Postęp", enPhases),
        LanguageOption("ro", "🇷🇴", "Română", "ÎNAPOI", "ÎNAINTE", "PORNEȘTE", "OMITE", "Progres", enPhases),
        LanguageOption("bg", "🇧🇬", "Български", "НАЗАД", "НАПРЕД", "СТАРТ", "ПРОПУСНИ", "Прогрес", enPhases),
        LanguageOption("sr", "🇷🇸", "Српски", "НАЗАД", "ДАЉЕ", "ПОЧНИ", "ПРЕСКОЧИ", "Напредак", enPhases),
        LanguageOption("hr", "🇭🇷", "Hrvatski", "PRETHODNO", "DALJE", "POKRENI", "PRESKOČI", "Napredak", enPhases),
        LanguageOption("sq", "🇦🇱", "Shqip", "PRAPA", "TJETRA", "FILLO", "KALO", "Progresi", enPhases),
        LanguageOption("tr", "🇹🇷", "Türkçe", "ÖNCEKİ", "SONRAKİ", "BAŞLA", "ATLA", "İlerleme", enPhases),
        LanguageOption("ru", "🇷🇺", "Русский", "НАЗАД", "ДАЛЕЕ", "НАЧАТЬ", "ПРОПУСТИТЬ", "Прогресс", enPhases),
        LanguageOption("uk", "🇺🇦", "Українська", "НАЗАД", "ДАЛІ", "ПОЧАТИ", "ПРОПУСТИТИ", "Прогрес", enPhases),
        LanguageOption("ar", "🇸🇦", "العربية", "السابق", "التالي", "ابدأ", "تخطي", "التقدم", enPhases),
        LanguageOption("he", "🇮🇱", "עברית", "הקודם", "הבא", "התחל", "דלג", "התקדמות", enPhases),
        LanguageOption("fa", "🇮🇷", "فارسی", "قبلی", "بعدی", "شروع", "رد کردن", "پیشرفت", enPhases),
        LanguageOption("hi", "🇮🇳", "हिन्दी", "पिछला", "अगला", "शुरू करें", "छोड़ें", "प्रगति", enPhases),
        LanguageOption("bn", "🇧🇩", "বাংলা", "পূর্ববর্তী", "পরবর্তী", "শুরু করুন", "এড়িয়ে যান", "অগ্রগতি", enPhases),
        LanguageOption("ur", "🇵🇰", "اردو", "پچھلا", "اگلا", "شروع کریں", "چھوڑیں", "پیشرفت", enPhases),
        LanguageOption("zh-CN", "🇨🇳", "简体中文", "上一步", "下一步", "开始", "跳过", "进度", enPhases),
        LanguageOption("zh-TW", "🇹🇼", "繁體中文", "上一步", "下一步", "開始", "跳過", "進度", enPhases),
        LanguageOption("ja", "🇯🇵", "日本語", "前へ", "次へ", "開始", "スキップ", "進行状況", enPhases),
        LanguageOption("ko", "🇰🇷", "한국어", "이전", "다음", "시작", "건너뛰기", "진행률", enPhases),
        LanguageOption("vi", "🇻🇳", "Tiếng Việt", "TRƯỚC", "TIẾP", "BẮT ĐẦU", "BỎ QUA", "Tiến độ", enPhases),
        LanguageOption("th", "🇹🇭", "ไทย", "ก่อนหน้า", "ถัดไป", "เริ่มต้น", "ข้าม", "ความคืบหน้า", enPhases),
        LanguageOption("id", "🇮🇩", "Bahasa Indonesia", "SEBELUMNYA", "LANJUT", "MULAI", "LEWATI", "Progres", enPhases),
        LanguageOption("ms", "🇲🇾", "Bahasa Melayu", "SEBELUM", "SETERUSNYA", "MULA", "LANGKAU", "Kemajuan", enPhases),
        LanguageOption("tl", "🇵🇭", "Filipino", "NAKARAAN", "SUSUNOD", "SIMULAN", "LAKTAWAN", "Progreso", enPhases),
        LanguageOption("sv", "🇸🇪", "Svenska", "FÖREGÅENDE", "NÄSTA", "STARTA", "HOPPA ÖVER", "Framsteg", enPhases),
        LanguageOption("no", "🇳🇴", "Norsk", "FORRIGE", "NESTE", "START", "HOPP OVER", "Fremdrift", enPhases),
        LanguageOption("da", "🇩🇰", "Dansk", "FORRIGE", "NÆSTE", "START", "SPRING OVER", "Fremskridt", enPhases),
        LanguageOption("fi", "🇫🇮", "Suomi", "EDELLINEN", "SEURAAVA", "ALOITA", "OHITA", "Edistyminen", enPhases),
        LanguageOption("cs", "🇨🇿", "Čeština", "ZPĚT", "DALŠÍ", "SPUSTIT", "PŘESKOČIT", "Průběh", enPhases),
        LanguageOption("sk", "🇸🇰", "Slovenčina", "SPÄŤ", "ĎALEJ", "SPUSTIŤ", "PRESKOČIŤ", "Priebeh", enPhases),
        LanguageOption("hu", "🇭🇺", "Magyar", "ELŐZŐ", "KÖVETKEZŐ", "INDÍTÁS", "KIHAGYÁS", "Folyamat", enPhases),
        LanguageOption("lt", "🇱🇹", "Lietuvių", "ATGAL", "TOLIAU", "PRADĖTI", "PRALEISTI", "Eiga", enPhases),
        LanguageOption("lv", "🇱🇻", "Latviešu", "IEPRIEKŠĒJAIS", "NĀKAMAIS", "SĀKT", "IZLAIST", "Progress", enPhases),
        LanguageOption("et", "🇪🇪", "Eesti", "EELMINE", "JÄRGMINE", "ALUSTA", "JÄTA VAHELE", "Edenemine", enPhases),
        LanguageOption("sl", "🇸🇮", "Slovenščina", "NAZAJ", "NAPREJ", "ZAČNI", "PRESKOČI", "Napredek", enPhases),
        LanguageOption("ka", "🇬🇪", "ქართული", "უკან", "შემდეგი", "დაწყება", "გამოტოვება", "პროგრესი", enPhases),
        LanguageOption("hy", "🇦🇲", "Հայերեն", "ՆԱԽՈՐԴ", "ՀԱՋՈՐԴ", "ՍԿՍԵԼ", "ԲԱՑ ԹՈՂՆԵԼ", "Ընթացք", enPhases),
        LanguageOption("az", "🇦🇿", "Azərbaycan", "ƏVVƏLKİ", "NÖVBƏTİ", "BAŞLA", "KEÇ", "İrəliləyiş", enPhases),
        LanguageOption("kk", "🇰🇿", "Қазақша", "АРТҚА", "КЕЛЕСІ", "БАСТАУ", "ӨТКІЗУ", "Барысы", enPhases),
        LanguageOption("sw", "🇰🇪", "Kiswahili", "NYUMA", "MBELE", "ANZA", "RUKA", "Maendeleo", enPhases)
    )
}