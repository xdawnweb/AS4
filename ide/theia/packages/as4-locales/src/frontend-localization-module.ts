import { FrontendApplicationContribution } from '@theia/core/lib/browser/frontend-application-contribution';
import { ContainerModule } from '@theia/core/shared/inversify';

export default new ContainerModule(bind => {
    bind(FrontendApplicationContribution).toConstantValue({
        initialize(): void {
            const locale = window.localStorage.getItem('localeId') ?? 'en';
            const rtl = locale === 'ar' || locale === 'fa';
            document.documentElement.lang = locale;
            document.documentElement.dir = rtl ? 'rtl' : 'ltr';
        }
    });
});
