package archi.docgen;

public class CssProvider {

    public static String getCss() {
        return """
            * { box-sizing: border-box; margin: 0; padding: 0; }
            body { font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; color: #333; background: #fafafa; }
            .header { background: linear-gradient(135deg, #0d47a1 0%, #1565c0 100%); color: white; padding: 2rem; text-align: center; }
            .header img { height: 50px; margin-bottom: 0.8rem; }
            .header h1 { font-size: 1.6rem; }
            .header .asset-type { opacity: 0.85; margin-top: 0.3rem; font-size: 0.95rem; }
            .header p { opacity: 0.85; margin-top: 0.5rem; }
            .header nav { margin-top: 1rem; }
            .header nav a { color: #bbdefb; text-decoration: none; margin: 0 0.8rem; font-size: 0.9rem; }
            .header nav a:hover { color: white; }
            .container { max-width: 960px; margin: 2rem auto; padding: 0 1.5rem; }
            .metadata { background: white; border: 1px solid #e0e0e0; border-radius: 8px; padding: 1.2rem; margin-bottom: 2rem; }
            .metadata h2 { font-size: 1.1rem; color: #0d47a1; margin-bottom: 0.8rem; }
            .metadata table { width: 100%; border-collapse: collapse; font-size: 0.88rem; }
            .metadata th { text-align: left; padding: 0.4rem 0.6rem; color: #555; width: 140px; vertical-align: top; }
            .metadata td { padding: 0.4rem 0.6rem; }
            .section { margin-bottom: 2rem; }
            .section h2 { font-size: 1.1rem; color: #0d47a1; border-bottom: 2px solid #e0e0e0; padding-bottom: 0.3rem; margin-bottom: 1rem; }
            .card-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 1rem; }
            .card { background: white; border: 1px solid #e0e0e0; border-radius: 8px; padding: 1.2rem; }
            .card:hover { box-shadow: 0 2px 8px rgba(0,0,0,0.08); }
            .card h3 { font-size: 1rem; margin-bottom: 0.3rem; }
            .card h3 a { color: #1565c0; text-decoration: none; }
            .card h3 a:hover { text-decoration: underline; }
            .card .ns { font-family: monospace; font-size: 0.78rem; color: #777; word-break: break-all; }
            .card .desc { font-size: 0.88rem; color: #555; margin-top: 0.4rem; }
            .card .category { font-size: 0.78rem; color: #0d47a1; font-weight: 600; text-transform: uppercase; margin-bottom: 0.3rem; }
            table.constraints { width: 100%; border-collapse: collapse; font-size: 0.88rem; margin-bottom: 1.5rem; }
            table.constraints th { text-align: left; padding: 0.5rem 0.6rem; border-bottom: 2px solid #e0e0e0; color: #555; background: #f5f5f5; }
            table.constraints td { padding: 0.5rem 0.6rem; border-bottom: 1px solid #f0f0f0; vertical-align: top; }
            table.constraints tr:hover { background: #fafafa; }
            code { font-size: 0.82rem; background: #f5f5f5; padding: 0.1rem 0.3rem; border-radius: 3px; }
            pre { background: #f5f5f5; padding: 1rem; border-radius: 6px; overflow-x: auto; font-size: 0.82rem; margin: 0.5rem 0 1rem 0; }
            a { color: #1565c0; }
            a:hover { text-decoration: underline; }
            .toc { background: white; border: 1px solid #e0e0e0; border-radius: 8px; padding: 1.2rem; margin-bottom: 2rem; }
            .toc h2 { font-size: 1rem; color: #0d47a1; margin-bottom: 0.6rem; }
            .toc ul { list-style: none; padding-left: 0; }
            .toc li { padding: 0.2rem 0; }
            .toc a { font-size: 0.9rem; }
            .tag { display: inline-block; background: #e3f2fd; color: #0d47a1; padding: 0.15rem 0.5rem; border-radius: 4px; font-size: 0.78rem; margin: 0.1rem 0.2rem; }
            .footer { text-align: center; padding: 1.5rem; color: #999; font-size: 0.85rem; margin-top: 2rem; border-top: 1px solid #eee; }
            .footer a { color: #777; }
            .shape-section { margin-bottom: 2rem; padding-top: 0.5rem; }
            .shape-section h3 { font-size: 1rem; color: #333; margin-bottom: 0.5rem; }
            .shape-section h3 a { color: #1565c0; }
            .sparql-block { margin: 0.5rem 0 1rem 0; }
            .sparql-block summary { cursor: pointer; color: #0d47a1; font-size: 0.88rem; }
            #tree-container { width: 100%; min-height: 500px; border: 1px solid #e0e0e0; border-radius: 8px; background: white; overflow: hidden; }
            .node circle { fill: #fff; stroke: #1565c0; stroke-width: 2px; cursor: pointer; }
            .node text { font-size: 12px; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif; }
            .node--leaf circle { fill: #bbdefb; }
            .link { fill: none; stroke: #ccc; stroke-width: 1.5px; }
            .tooltip { position: absolute; background: white; border: 1px solid #ccc; border-radius: 6px; padding: 0.8rem; font-size: 0.85rem; max-width: 300px; box-shadow: 0 2px 8px rgba(0,0,0,0.15); pointer-events: none; z-index: 100; }
            .search-box { margin-bottom: 1rem; }
            .search-box input { width: 100%; padding: 0.6rem; border: 1px solid #e0e0e0; border-radius: 6px; font-size: 0.9rem; }
            .view-toggle { margin-bottom: 1rem; }
            .view-toggle button { padding: 0.4rem 1rem; border: 1px solid #1565c0; background: white; color: #1565c0; border-radius: 4px; cursor: pointer; font-size: 0.85rem; margin-right: 0.5rem; }
            .view-toggle button.active { background: #1565c0; color: white; }
            .static-list { display: none; }
            .static-list ul { padding-left: 1.2rem; }
            .static-list li { padding: 0.2rem 0; font-size: 0.9rem; }
            .static-list .concept-def { color: #666; font-size: 0.82rem; margin-left: 0.3rem; }
            """;
    }
}
