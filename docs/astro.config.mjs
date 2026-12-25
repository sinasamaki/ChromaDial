// @ts-check
import { defineConfig } from 'astro/config';
import starlight from '@astrojs/starlight';
import { sidebar } from './src/sidebar.mjs';
import { pluginCollapsibleSections, pluginCollapsibleSectionsTexts } from '@expressive-code/plugin-collapsible-sections';

// Only imports are ever folded, so say so.
pluginCollapsibleSectionsTexts.overrideTexts(undefined, {
	collapsedLines: '{lineCount} {lineCount;1=import;other=imports}',
});

// https://astro.build/config
export default defineConfig({
    site: 'https://chromadial.sinasamaki.com',
	integrations: [
		starlight({
			title: 'ChromaDial',
			// Folds away the imports at the top of each example (`collapse={1-N}`). The copy button
			// still includes them.
			expressiveCode: {
				plugins: [pluginCollapsibleSections()],
				styleOverrides: {
					collapsibleSections: {
						closedBackgroundColor: 'transparent',
						closedBorderColor: 'transparent',
						closedTextColor: 'var(--sl-color-gray-3)',
						openBackgroundColorCollapsible: 'transparent',
					},
				},
			},
			customCss: ['./src/styles/custom.css'],
			components: {
				ThemeSelect: './src/components/ThemeSelect.astro',
				Hero: './src/components/Hero.astro',
				Search: './src/components/Search.astro',
				PageFrame: './src/components/PageFrame.astro',
			},
			social: [{ icon: 'github', label: 'GitHub', href: 'https://github.com/sinasamaki/ChromaDial' }],
			sidebar,
		}),
	],
});
