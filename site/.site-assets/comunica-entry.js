// Entry point for bundling Comunica QueryEngine for browser use.
// Built with: npx esbuild .site-assets/comunica-entry.js --bundle --format=esm --outfile=.site-assets/comunica-bundle.js --platform=browser
import { QueryEngine } from '@comunica/query-sparql';
window.ComunicaQueryEngine = QueryEngine;
