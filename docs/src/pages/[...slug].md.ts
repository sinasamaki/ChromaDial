import type { APIRoute, GetStaticPaths } from 'astro';
import { getSections } from '../llms';

export const getStaticPaths = (async () => {
	const sections = await getSections(new URL(import.meta.env.SITE));
	return sections.flatMap(({ pages }) =>
		pages.map(({ slug, markdown }) => ({ params: { slug }, props: { markdown } }))
	);
}) satisfies GetStaticPaths;

export const GET: APIRoute = ({ props }) => new Response(props.markdown);
