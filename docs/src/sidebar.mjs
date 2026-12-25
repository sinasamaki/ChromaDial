// Shared by the site's sidebar (astro.config.mjs) and the llms.txt index (llms.ts).
export const sidebar = [
	{
		label: 'Getting Started',
		items: [
			{ label: 'Introduction', slug: 'guides/introduction' },
			{ label: 'Installation', slug: 'guides/installation' },
		],
	},
	{
		label: 'Components',
		items: [
			{ label: 'Dial Basics', slug: 'components/dial-basics' },
			{ label: 'Ready-made Dials', slug: 'components/ready-made-dials' },
			{ label: 'Default Dial Colors', slug: 'components/dial-colors' },
			{ label: 'Custom Thumb & Track', slug: 'components/customization' },
			{ label: 'State-based API', slug: 'components/state-based-api' },
			{ label: 'Common Patterns', slug: 'components/common-patterns' },
			{ label: 'Overshoot', slug: 'components/overshoot' },
			{ label: 'Fling', slug: 'components/fling' },
			{ label: 'Loop', slug: 'components/loop' },
			{ label: 'Responding to Input', slug: 'components/responding-to-input' },
		],
	},
	{
		label: 'API Reference',
		items: [
			{ label: 'DialState', slug: 'reference/dial-state' },
			{ label: 'DialColors', slug: 'reference/dial-colors' },
			{ label: 'DialLayout', slug: 'reference/dial-layout' },
			{ label: 'RadiusMode', slug: 'reference/radius-mode' },
		],
	},
];
