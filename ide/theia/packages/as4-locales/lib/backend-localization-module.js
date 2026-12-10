import { ContainerModule } from '@theia/core/shared/inversify';
import { LocalizationContribution } from '@theia/core/lib/node/i18n/localization-contribution';
import french from '@theia/core/i18n/nls.fr.json' with { type: 'json' };
import spanish from '@theia/core/i18n/nls.es.json' with { type: 'json' };
function flattenTranslations(source) {
    const result = {};
    function visit(value, prefix = '') {
        for (const [key, entry] of Object.entries(value)) {
            const fullKey = prefix ? `${prefix}/${key}` : key;
            if (typeof entry === 'string') {
                result[fullKey] = entry;
            }
            else if (entry !== null && typeof entry === 'object' && !Array.isArray(entry)) {
                visit(entry, fullKey);
            }
        }
    }
    visit(source);
    return result;
}
const localeDefinitions = [
    {
        languageId: 'en-GB',
        languageName: 'English (United Kingdom)',
        localizedLanguageName: 'English (United Kingdom)',
        languagePack: true,
        translations: {}
    },
    {
        languageId: 'fr-CA',
        languageName: 'French (Canada)',
        localizedLanguageName: 'Français (Canada)',
        languagePack: true,
        translations: flattenTranslations(french)
    },
    {
        languageId: 'fr-FR',
        languageName: 'French (France)',
        localizedLanguageName: 'Français (France)',
        languagePack: true,
        translations: flattenTranslations(french)
    },
    {
        languageId: 'es-MX',
        languageName: 'Spanish (Mexico)',
        localizedLanguageName: 'Español (México)',
        languagePack: true,
        translations: flattenTranslations(spanish)
    },
    {
        languageId: 'es-ES',
        languageName: 'Spanish (Spain)',
        localizedLanguageName: 'Español (España)',
        languagePack: true,
        translations: flattenTranslations(spanish)
    },
    {
        languageId: 'fa',
        languageName: 'Persian',
        localizedLanguageName: 'فارسی',
        languagePack: true,
        translations: {}
    },
    {
        languageId: 'ar',
        languageName: 'Arabic',
        localizedLanguageName: 'العربية',
        languagePack: true,
        translations: {}
    }
];
export default new ContainerModule(bind => {
    bind(LocalizationContribution).toConstantValue({
        registerLocalizations(registry) {
            for (const localization of localeDefinitions) {
                registry.registerLocalization(localization);
            }
        }
    });
});
