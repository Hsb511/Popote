package com.team23.data.locale_info

import com.team23.domain.locale_info.LocaleProvider

internal class SystemLocaleProvider : LocaleProvider {
    override fun currentLanguageTag(): String = systemLanguageTag()
}
