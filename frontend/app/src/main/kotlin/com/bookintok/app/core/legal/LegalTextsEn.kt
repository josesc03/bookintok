package com.bookintok.app.core.legal

/**
 * English translation of [LegalTexts]. The Spanish version is the one that applies, which the
 * introduction of each document says.
 */
internal object LegalTextsEn {
    private const val UPDATED = "27 November 2026"
    private const val TRANSLATION_NOTE = "This is a translation: if it differs from the Spanish version, the Spanish version applies."

    fun privacy(owner: String, email: String) = LegalDocument(
        title = "Privacy policy",
        updated = UPDATED,
        intro = "Bookintok is a free app for swapping books with people nearby. " +
            "Here we explain what data we use, what for, and how you can control it. $TRANSLATION_NOTE",
        sections = listOf(
            LegalSection(
                "Who is responsible",
                listOf(
                    "The data controller is $owner. You can write to $email with any question about your data.",
                    "Bookintok is a non-profit personal project: it does not sell data, show ads or use analytics tools.",
                ),
            ),
            LegalSection(
                "What data we process",
                listOf(
                    "Account: your email and the identifier of your sign-in account (Firebase), your username and, if you give it, your display name.",
                    "Approximate location: we store your position rounded to about 1 km and the name of the town or province. We never store your exact position, and the app only asks the system for your approximate location.",
                    "Books and photos: what you publish. When you upload a photo we remove its metadata (including the place where it was taken).",
                    "Chats and ratings: the messages you send and the ratings you give or receive.",
                    "Notifications: a device identifier to send you alerts.",
                    "Safety: the users you block and the reports you send or receive.",
                ),
            ),
            LegalSection(
                "What for, and on what legal basis",
                listOf(
                    "To provide the service: showing nearby books and managing swaps and chats (performance of the terms of use, art. 6.1.b GDPR).",
                    "To keep the community safe: reviewing reports and applying blocks (legitimate interest, art. 6.1.f GDPR).",
                    "To send you notifications, only if you allow them on your phone; you can turn them off at any time in Settings.",
                ),
            ),
            LegalSection(
                "Who can see your data",
                listOf(
                    "Other users see your username, your books, your ratings and your town with a rounded distance. They never see your email or your position.",
                    "Providers: Google Firebase handles sign-in and notifications as data processor. This may involve transfers outside the European Economic Area, covered by the EU-US Data Privacy Framework and standard contractual clauses.",
                    "Maps: when you use the map, your phone downloads the images from the OpenStreetMap servers, which receive your IP address.",
                    "We do not share your data with anyone else unless required by law.",
                ),
            ),
            LegalSection(
                "How long we keep it",
                listOf(
                    "For as long as you have an account. If you delete it from Settings, we erase your profile, your books and photos, your swaps with their chats (the messages of both participants), your ratings, your blocks and your devices.",
                ),
            ),
            LegalSection(
                "Your rights",
                listOf(
                    "You can access, correct or erase your data, object to or restrict its use, or ask for a copy by writing to $email. You can delete your account yourself from Settings.",
                    "If you think we have not handled your data properly, you can file a complaint with the Spanish Data Protection Agency (www.aepd.es).",
                ),
            ),
            LegalSection(
                "Minimum age",
                listOf("You must be at least 14 years old to use Bookintok."),
            ),
            LegalSection(
                "Changes",
                listOf("If we change this policy, we will update the date above and let you know in the app if the change is important."),
            ),
        ),
    )

    fun terms(email: String) = LegalDocument(
        title = "Terms of use",
        updated = UPDATED,
        intro = "By creating a Bookintok account you accept these terms. They are few and simple. $TRANSLATION_NOTE",
        sections = listOf(
            LegalSection(
                "What Bookintok is",
                listOf(
                    "A free service for individuals to swap books. Bookintok does not sell books, charge fees or handle payments.",
                ),
            ),
            LegalSection(
                "Your account",
                listOf(
                    "You must be at least 14 years old and use real data. Each person can have one account and is responsible for what is done with it.",
                ),
            ),
            LegalSection(
                "Community rules",
                listOf(
                    "Only publish books that are yours, with real photos and descriptions.",
                    "Selling or asking for money, publishing illegal, offensive or sexual content, harassing other users, sending spam, attempting scams and sharing other people's personal data are not allowed.",
                ),
            ),
            LegalSection(
                "Swaps",
                listOf(
                    "Swaps are an agreement between users. Bookintok does not take part in them and does not guarantee the condition of the books or that the other person keeps their word.",
                    "For your safety, meet in public places and do not share more data than needed.",
                ),
            ),
            LegalSection(
                "Reports and moderation",
                listOf(
                    "You can report or block any user from their profile or from the chat. We review reports and may remove content or suspend accounts that break these rules.",
                ),
            ),
            LegalSection(
                "Your content",
                listOf(
                    "What you publish is still yours. You give us permission to show it in the app while it is published.",
                ),
            ),
            LegalSection(
                "Liability",
                listOf(
                    "We offer the service as it is, without guaranteeing that it is always available. As far as the law allows, we are not liable for damage arising from swaps between users.",
                ),
            ),
            LegalSection(
                "Leaving and changes",
                listOf(
                    "You can delete your account whenever you want from Settings. If we change these terms, we will tell you in the app.",
                ),
            ),
            LegalSection(
                "Applicable law and contact",
                listOf("These terms are governed by Spanish law. For any question write to $email."),
            ),
        ),
    )
}
