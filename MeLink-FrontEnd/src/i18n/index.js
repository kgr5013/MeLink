import i18n from 'i18next'
import { initReactI18next } from 'react-i18next'
import ko from './locales/ko.json'
import vi from './locales/vi.json'

i18n.use(initReactI18next).init({
  resources: {
    ko: { translation: ko },
    vi: { translation: vi },
  },
  lng: localStorage.getItem('lang') ?? 'vi',
  fallbackLng: 'ko',
  interpolation: { escapeValue: false },
})

i18n.on('languageChanged', (lang) => localStorage.setItem('lang', lang))

export default i18n
