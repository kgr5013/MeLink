import { useTranslation } from 'react-i18next'

export default function HomePage() {
  const { t, i18n } = useTranslation()

  return (
    <main className="p-8">
      <h1 className="text-2xl font-bold">MẹLink</h1>
      <p className="mt-2">{t('home.welcome')}</p>
      <button
        className="mt-4 rounded bg-blue-600 px-4 py-2 text-white"
        onClick={() => i18n.changeLanguage(i18n.language === 'ko' ? 'vi' : 'ko')}
      >
        한국어 / Tiếng Việt
      </button>
    </main>
  )
}
