// The docs as plain Markdown for AI agents: /llms.txt is an index, /llms-full.txt is every page in
// one file, and each page is also served at its own address with .md on the end.
import { getCollection } from 'astro:content';
import { sidebar } from './sidebar.mjs';

const summary =
	'Circular dials and knobs for Compose Multiplatform: Android, iOS, desktop (JVM) and web. ' +
	'Maven: `com.sinasamaki:chroma-dial`. Package: `com.sinasamaki.chroma.dial`.';

const keyFacts = `- To work with values in your own range, use the state-based \`Dial\`: \`val state = rememberDialState(initialMappedValue = 21f)\`, then \`Dial(state = state, valueRange = 16f..28f)\`, and read \`state.mappedValue\`.
- \`degree\` is how far the dial has turned from its start, \`0f..sweepDegrees\`. It is not a screen angle. \`startDegrees\` and \`absoluteDegree\` are screen angles, with 0° at 12 o'clock.
- \`state.value\` is always 0 to 1. \`state.mappedValue\` is in \`valueRange\`. Round it with \`roundToInt()\`, not \`toInt()\`.
- Always give a \`Dial\` a size, like \`Modifier.size(200.dp)\`. The ready-made dials have a default size.
- Every example that defines a composable is a complete file, imports included. Text and buttons come from Material 3, which ChromaDial does not depend on.`;

/** Every page in the sidebar, in order, with its Markdown cleaned up for reading as plain text. */
export async function getSections(site: URL) {
	const docs = new Map((await getCollection('docs')).map((entry) => [entry.id, entry]));
	return sidebar.map(({ label, items }) => ({
		label,
		pages: items.map(({ slug }) => {
			const entry = docs.get(slug);
			if (!entry) throw new Error(`No docs page for the sidebar entry "${slug}"`);
			const { title, description } = entry.data;
			return {
				slug,
				title,
				description,
				url: new URL(`${slug}.md`, site).href,
				markdown: `# ${title}\n\n> ${description}\n\n${clean(entry.body ?? '', site)}\n`,
			};
		}),
	}));
}

function clean(body: string, site: URL) {
	return body
		// Live demos: a wrapper div holding a video and a host div.
		.replace(/^<div class="live-demo[^]*?^<\/div>\n+/gm, '')
		.replace(/^(```\w+) collapse=\{[^}]*\}/gm, '$1')
		// Links between pages lead to their Markdown versions.
		.replace(/\]\(\/([\w/-]+)\/(#[\w-]+)?\)/g, (_, slug, hash = '') => `](${new URL(`${slug}.md`, site)}${hash})`)
		.replace(/\]\(\/(llms[\w-]*\.txt)\)/g, (_, file) => `](${new URL(file, site)})`)
		.trim();
}

export async function llmsIndex(site: URL) {
	const sections = (await getSections(site)).map(
		({ label, pages }) =>
			`## ${label}\n\n${pages.map((p) => `- [${p.title}](${p.url}): ${p.description}`).join('\n')}`
	);
	return `# ChromaDial\n\n> ${summary}\n\n${keyFacts}\n\nAll pages in one file: ${new URL('llms-full.txt', site)}\n\n${sections.join('\n\n')}\n`;
}

export async function llmsFull(site: URL) {
	const pages = (await getSections(site)).flatMap(({ pages }) => pages.map((p) => p.markdown));
	return `# ChromaDial\n\n> ${summary}\n\n${keyFacts}\n\n${pages.join('\n')}`;
}
