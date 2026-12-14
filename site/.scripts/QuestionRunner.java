import org.eclipse.rdf4j.model.IRI;
import org.eclipse.rdf4j.model.Resource;
import org.eclipse.rdf4j.model.Value;
import org.eclipse.rdf4j.model.util.Values;
import org.eclipse.rdf4j.model.vocabulary.RDF;
import org.eclipse.rdf4j.model.vocabulary.RDF4J;
import org.eclipse.rdf4j.query.BindingSet;
import org.eclipse.rdf4j.query.QueryLanguage;
import org.eclipse.rdf4j.query.TupleQuery;
import org.eclipse.rdf4j.query.TupleQueryResult;
import org.eclipse.rdf4j.query.impl.SimpleDataset;
import org.eclipse.rdf4j.repository.Repository;
import org.eclipse.rdf4j.repository.RepositoryConnection;
import org.eclipse.rdf4j.repository.sail.SailRepository;
import org.eclipse.rdf4j.rio.RDFFormat;
import org.eclipse.rdf4j.sail.memory.MemoryStore;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runs the model questions (arch:ModelQuestion) of the given question sets against an example model,
 * and checks them.
 *
 * Usage:
 *   java QuestionRunner --expect=<expected.tsv> --model=<model.ttl> <document.ttl> [document.ttl ...]
 *
 * The documents — question sets and the metamodel documents they read — are each loaded into a named
 * graph; the model into the default graph. Each question is asked as a tool asks it: the PREFIX lines its
 * sh:prefixes resource declares, its declared parameters pre-bound with VALUES at the start of the
 * outermost WHERE group. It is asked in four ways, which must give the same rows:
 *
 *   - the metamodel in named graphs (as a modelling tool loads it) and merged into the default graph (as a
 *     single file or a triplestore with a union default graph has it);
 *   - the model as written, and with every core class (arch:ModelConcept, arch:Element,
 *     arch:QualifiedRelationship, arch:View) and abstract class each concept is an instance of asserted
 *     beside its own type, as converters assert them and RDFS inference adds them.
 *
 * Each question runs with all its parameters bound and with its required ones only. The expected file
 * gives, per case, the question, its bindings and, for one result column, exactly the values it must
 * hold; every finding question (arch:resultIsFinding true) must have a case.
 *
 * Expected file: tab-separated; "#" starts a comment; "@prefix<TAB>name<TAB>namespace" declares a
 * prefix for the lines below; a line whose question is "*" gives the default bindings
 * ("name=value" separated by spaces); every other line is
 * "question<TAB>bindings or -<TAB>column<TAB>values or -".
 *
 * Exit code 0 when every question passes, 1 otherwise, 2 on a usage error.
 */
public class QuestionRunner {

    private static final String ARCH = "https://meta.linked.archi/core#";
    private static final String SH = "http://www.w3.org/ns/shacl#";
    private static final String RDFS = "http://www.w3.org/2000/01/rdf-schema#";
    private static final Set<String> CORE_CLASSES = Set.of(
            ARCH + "ModelConcept", ARCH + "Element", ARCH + "QualifiedRelationship", ARCH + "View");

    record Parameter(String name, boolean optional) {}

    record Question(String iri, String text, boolean finding, List<Parameter> parameters, Map<String, String> prefixes) {}

    record Case(String question, Map<String, String> bindings, String column, Set<String> expected, int line) {}

    public static void main(String[] args) throws Exception {
        String expectPath = null;
        String modelPath = null;
        List<String> documents = new ArrayList<>();
        for (String arg : args) {
            if (arg.startsWith("--expect=")) expectPath = arg.substring("--expect=".length());
            else if (arg.startsWith("--model=")) modelPath = arg.substring("--model=".length());
            else documents.add(arg);
        }
        if (expectPath == null || modelPath == null || documents.isEmpty()) {
            System.err.println("Usage: java QuestionRunner --expect=<expected.tsv> --model=<model.ttl> <document.ttl> [...]");
            System.exit(2);
        }

        Repository repository = new SailRepository(new MemoryStore());
        repository.init();
        int failures = 0;
        try (RepositoryConnection connection = repository.getConnection()) {
            List<IRI> graphs = new ArrayList<>();
            for (String document : documents) {
                IRI graph = Values.iri(new File(document).getAbsoluteFile().toURI().toString());
                connection.add(new File(document), null, RDFFormat.TURTLE, graph);
                graphs.add(graph);
            }
            connection.add(new File(modelPath), null, RDFFormat.TURTLE);

            SimpleDataset named = new SimpleDataset();
            named.addDefaultGraph(RDF4J.NIL);
            graphs.forEach(named::addNamedGraph);
            SimpleDataset merged = new SimpleDataset();
            merged.addDefaultGraph(RDF4J.NIL);
            graphs.forEach(merged::addDefaultGraph);

            Map<String, String> prefixes = new HashMap<>();
            Map<String, String> defaults = new HashMap<>();
            List<Case> cases = readCases(Path.of(expectPath), prefixes, defaults);
            List<Question> questions = listQuestions(connection, named);
            if (questions.isEmpty()) {
                System.out.println("✗ No model questions in the documents given.");
                System.exit(1);
            }

            // The answers on the model as written, then with the inferable types added.
            Map<String, List<Set<String>>> plain = new LinkedHashMap<>();
            Map<String, String> errors = new LinkedHashMap<>();
            ask(connection, questions, cases, defaults, named, merged, plain, errors);
            addInferableTypes(connection, named);
            Map<String, List<Set<String>>> inferred = new LinkedHashMap<>();
            ask(connection, questions, cases, defaults, named, merged, inferred, errors);

            for (Question question : questions) {
                String name = shortName(question.iri(), prefixes);
                List<String> problems = new ArrayList<>();
                for (Map.Entry<String, String> error : errors.entrySet()) {
                    if (error.getKey().startsWith(question.iri() + " ")) problems.add(error.getValue());
                }
                for (Map.Entry<String, List<Set<String>>> run : plain.entrySet()) {
                    if (!run.getKey().startsWith(question.iri() + " ")) continue;
                    List<Set<String>> answers = new ArrayList<>(run.getValue());
                    answers.addAll(inferred.getOrDefault(run.getKey(), List.of()));
                    String[] ways = {"named graphs", "merged", "named graphs, inferred types", "merged, inferred types"};
                    for (int i = 1; i < answers.size(); i++) {
                        if (!answers.get(i).equals(answers.get(0))) {
                            problems.add(run.getKey().substring(question.iri().length() + 1) + ": " + ways[i]
                                    + " answers differently from " + ways[0] + diff(answers.get(0), answers.get(i)));
                        }
                    }
                }
                boolean covered = false;
                for (Case c : cases) {
                    if (!c.question().equals(question.iri())) continue;
                    covered = true;
                    List<Set<String>> answer = plain.get(question.iri() + " case " + c.line());
                    if (answer == null) continue;
                    Set<String> got = answer.get(0).isEmpty() ? Set.of() : column(answer.get(0), c.column());
                    if (!got.equals(c.expected())) {
                        problems.add("line " + c.line() + ": ?" + c.column() + " is " + shortNames(got, prefixes)
                                + ", expected " + shortNames(c.expected(), prefixes));
                    }
                }
                if (question.finding() && !covered) problems.add("a finding question without an expected case");
                if (problems.isEmpty()) {
                    System.out.println("  ✓ " + name);
                } else {
                    failures++;
                    System.out.println("  ✗ " + name);
                    problems.forEach(p -> System.out.println("      " + p));
                }
            }
            for (Case c : cases) {
                if (questions.stream().noneMatch(q -> q.iri().equals(c.question()))) {
                    failures++;
                    System.out.println("  ✗ line " + c.line() + ": no question " + shortName(c.question(), prefixes));
                }
            }
            System.out.println();
            System.out.println(failures == 0
                    ? "✓ " + questions.size() + " questions answer as expected."
                    : "✗ " + failures + " of " + questions.size() + " questions failed.");
        } finally {
            repository.shutDown();
        }
        System.exit(failures == 0 ? 0 : 1);
    }

    // ── Asking ───────────────────────────────────────────────────────

    /** Each question with all its parameters, with its required ones only, and for each expected case. */
    private static void ask(RepositoryConnection connection, List<Question> questions, List<Case> cases,
                            Map<String, String> defaults, SimpleDataset named, SimpleDataset merged,
                            Map<String, List<Set<String>>> answers, Map<String, String> errors) {
        for (Question question : questions) {
            Map<String, String> required = new HashMap<>();
            for (Parameter p : question.parameters()) {
                if (!p.optional() && defaults.containsKey(p.name())) required.put(p.name(), defaults.get(p.name()));
            }
            Map<String, Map<String, String>> runs = new LinkedHashMap<>();
            runs.put("all parameters", defaults);
            runs.put("required parameters", required);
            for (Case c : cases) {
                if (!c.question().equals(question.iri())) continue;
                Map<String, String> bindings = new HashMap<>(defaults);
                bindings.putAll(c.bindings());
                runs.put("case " + c.line(), bindings);
            }
            for (Map.Entry<String, Map<String, String>> run : runs.entrySet()) {
                String key = question.iri() + " " + run.getKey();
                try {
                    String text = build(question, run.getValue());
                    answers.computeIfAbsent(key, k -> new ArrayList<>()).add(rows(connection, text, named));
                    answers.get(key).add(rows(connection, text, merged));
                } catch (Exception e) {
                    errors.putIfAbsent(key, run.getKey() + ": " + e.getMessage());
                }
            }
        }
    }

    /** The query as a tool sends it: PREFIX lines, then the text with the declared parameters pre-bound. */
    static String build(Question question, Map<String, String> bindings) {
        List<String> values = new ArrayList<>();
        for (Parameter p : question.parameters()) {
            String value = bindings.get(p.name());
            if (value == null) {
                if (!p.optional()) throw new IllegalArgumentException("required ?" + p.name() + " has no value");
                continue;
            }
            values.add("VALUES ?" + p.name() + " { <" + value + "> }");
        }
        StringBuilder query = new StringBuilder();
        new TreeMap<>(question.prefixes()).forEach((prefix, ns) -> query.append("PREFIX ").append(prefix).append(": <").append(ns).append(">\n"));
        String text = question.text();
        if (!values.isEmpty()) {
            int at = whereGroupStart(text);
            if (at < 0) throw new IllegalArgumentException("no WHERE group to pre-bind into");
            text = text.substring(0, at + 1) + "\n  " + String.join("\n  ", values) + text.substring(at + 1);
        }
        return query.append(text).toString();
    }

    /** Offset of the "{" opening the outermost WHERE group: strings, IRIs and comments masked first. */
    static int whereGroupStart(String sparql) {
        String masked = mask(sparql, "\"\"\"[\\s\\S]*?\"\"\"|'''[\\s\\S]*?'''|\"(?:[^\"\\\\\\n]|\\\\.)*\"|'(?:[^'\\\\\\n]|\\\\.)*'");
        masked = mask(masked, "<[^<>\"{}|^`\\\\\\s]*>");
        masked = mask(masked, "#[^\\n]*");
        Matcher where = Pattern.compile("(?i)\\bWHERE\\b").matcher(masked);
        return masked.indexOf('{', where.find() ? where.end() : 0);
    }

    private static String mask(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) m.appendReplacement(out, Matcher.quoteReplacement(m.group().replaceAll("[^\\n]", " ")));
        m.appendTail(out);
        return out.toString();
    }

    /** The rows of a SELECT, each as "name=value" cells, with GROUP_CONCAT lists put in order. */
    private static Set<String> rows(RepositoryConnection connection, String text, SimpleDataset dataset) {
        TupleQuery query = connection.prepareTupleQuery(QueryLanguage.SPARQL, text);
        query.setDataset(dataset);
        Set<String> rows = new TreeSet<>();
        try (TupleQueryResult result = query.evaluate()) {
            List<String> names = result.getBindingNames();
            while (result.hasNext()) {
                BindingSet row = result.next();
                List<String> cells = new ArrayList<>();
                for (String name : names) {
                    Value v = row.getValue(name);
                    if (v == null) continue;
                    String[] parts = v.stringValue().split("; ");
                    Arrays.sort(parts);
                    cells.add(name + "=" + String.join("; ", parts));
                }
                rows.add(String.join("\t", cells));
            }
        }
        return rows;
    }

    private static Set<String> column(Set<String> rows, String name) {
        Set<String> values = new TreeSet<>();
        for (String row : rows) {
            for (String cell : row.split("\t")) {
                if (cell.startsWith(name + "=")) values.add(cell.substring(name.length() + 1));
            }
        }
        return values;
    }

    private static String diff(Set<String> a, Set<String> b) {
        Set<String> missing = new TreeSet<>(a);
        missing.removeAll(b);
        Set<String> extra = new TreeSet<>(b);
        extra.removeAll(a);
        return (missing.isEmpty() ? "" : "; lacks " + missing) + (extra.isEmpty() ? "" : "; adds " + extra);
    }

    // ── The questions ────────────────────────────────────────────────

    private static List<Question> listQuestions(RepositoryConnection connection, SimpleDataset named) {
        String prologue = "PREFIX arch: <" + ARCH + ">\nPREFIX sh: <" + SH + ">\n";
        Map<String, Question> byIri = new TreeMap<>();
        for (BindingSet row : select(connection, named, prologue
                + "SELECT ?q ?text ?finding WHERE { GRAPH ?g { ?q a arch:ModelQuestion ; sh:select ?text "
                + "OPTIONAL { ?q arch:resultIsFinding ?finding } } }")) {
            String iri = row.getValue("q").stringValue();
            boolean finding = row.getValue("finding") != null && row.getValue("finding").stringValue().equals("true");
            byIri.put(iri, new Question(iri, row.getValue("text").stringValue(), finding, new ArrayList<>(), new HashMap<>()));
        }
        for (BindingSet row : select(connection, named, prologue
                + "SELECT ?q ?path ?optional WHERE { GRAPH ?g { ?q a arch:ModelQuestion ; sh:parameter ?p . ?p sh:path ?path "
                + "OPTIONAL { ?p sh:optional ?optional } } }")) {
            Question q = byIri.get(row.getValue("q").stringValue());
            if (q == null) continue;
            String path = row.getValue("path").stringValue();
            String name = path.substring(Math.max(path.lastIndexOf('#'), path.lastIndexOf('/')) + 1);
            boolean optional = row.getValue("optional") != null && row.getValue("optional").stringValue().equals("true");
            q.parameters().add(new Parameter(name, optional));
        }
        for (BindingSet row : select(connection, named, prologue
                + "SELECT ?q ?prefix ?namespace WHERE { GRAPH ?g { ?q a arch:ModelQuestion ; sh:prefixes ?declarer } "
                + "GRAPH ?h { ?declarer sh:declare ?d . ?d sh:prefix ?prefix ; sh:namespace ?namespace } }")) {
            Question q = byIri.get(row.getValue("q").stringValue());
            if (q != null) q.prefixes().put(row.getValue("prefix").stringValue(), row.getValue("namespace").stringValue());
        }
        return new ArrayList<>(byIri.values());
    }

    private static List<BindingSet> select(RepositoryConnection connection, SimpleDataset dataset, String text) {
        TupleQuery query = connection.prepareTupleQuery(QueryLanguage.SPARQL, text);
        query.setDataset(dataset);
        List<BindingSet> rows = new ArrayList<>();
        try (TupleQueryResult result = query.evaluate()) {
            while (result.hasNext()) rows.add(result.next());
        }
        return rows;
    }

    // ── Inferable types ──────────────────────────────────────────────

    /**
     * Assert, for every concept of the model, each core class and each abstract class it is an instance of
     * through rdfs:subClassOf in any document — what converters assert and RDFS inference adds.
     */
    private static void addInferableTypes(RepositoryConnection connection, SimpleDataset named) {
        String prologue = "PREFIX arch: <" + ARCH + ">\nPREFIX rdfs: <" + RDFS + ">\n";
        Map<String, Set<String>> superclasses = new HashMap<>();
        for (BindingSet row : select(connection, named, prologue
                + "SELECT ?c ?d WHERE { { ?c rdfs:subClassOf ?d } UNION { GRAPH ?g { ?c rdfs:subClassOf ?d } } }")) {
            superclasses.computeIfAbsent(row.getValue("c").stringValue(), k -> new HashSet<>()).add(row.getValue("d").stringValue());
        }
        Set<String> abstractClasses = new HashSet<>();
        for (BindingSet row : select(connection, named, prologue
                + "SELECT ?c WHERE { { ?c arch:isAbstractClass true } UNION { GRAPH ?g { ?c arch:isAbstractClass true } } }")) {
            abstractClasses.add(row.getValue("c").stringValue());
        }
        Map<Resource, Set<String>> typesOf = new HashMap<>();
        for (BindingSet row : select(connection, named, prologue
                + "SELECT ?s ?c WHERE { ?s arch:inModel ?model ; a ?c }")) {
            typesOf.computeIfAbsent((Resource) row.getValue("s"), k -> new HashSet<>()).add(row.getValue("c").stringValue());
        }
        for (Map.Entry<Resource, Set<String>> concept : typesOf.entrySet()) {
            Set<String> seen = new HashSet<>(concept.getValue());
            Deque<String> queue = new ArrayDeque<>(concept.getValue());
            while (!queue.isEmpty()) {
                for (String superclass : superclasses.getOrDefault(queue.pop(), Set.of())) {
                    if (!seen.add(superclass)) continue;
                    queue.push(superclass);
                    if (CORE_CLASSES.contains(superclass) || abstractClasses.contains(superclass)) {
                        connection.add(concept.getKey(), RDF.TYPE, Values.iri(superclass));
                    }
                }
            }
        }
    }

    // ── The expected file ────────────────────────────────────────────

    private static List<Case> readCases(Path path, Map<String, String> prefixes, Map<String, String> defaults) throws Exception {
        List<Case> cases = new ArrayList<>();
        List<String> lines = Files.readAllLines(path);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] cells = line.split("\t");
            if (cells[0].equals("@prefix")) {
                prefixes.put(cells[1], cells[2]);
                continue;
            }
            if (cells[0].equals("*")) {
                defaults.putAll(bindings(cells.length > 1 ? cells[1] : "-", prefixes));
                continue;
            }
            if (cells.length != 4) throw new IllegalArgumentException(path + ":" + (i + 1) + ": four tab-separated cells expected");
            Set<String> expected = new TreeSet<>();
            if (!cells[3].equals("-")) for (String v : cells[3].trim().split("\\s+")) expected.add(expand(v, prefixes));
            cases.add(new Case(expand(cells[0], prefixes), bindings(cells[1], prefixes), cells[2], expected, i + 1));
        }
        return cases;
    }

    private static Map<String, String> bindings(String cell, Map<String, String> prefixes) {
        Map<String, String> bindings = new HashMap<>();
        if (cell.equals("-")) return bindings;
        for (String pair : cell.trim().split("\\s+")) {
            int eq = pair.indexOf('=');
            bindings.put(pair.substring(0, eq), expand(pair.substring(eq + 1), prefixes));
        }
        return bindings;
    }

    private static String expand(String curie, Map<String, String> prefixes) {
        int colon = curie.indexOf(':');
        if (colon < 0 || curie.startsWith("http")) return curie;
        String ns = prefixes.get(curie.substring(0, colon));
        if (ns == null) throw new IllegalArgumentException("unknown prefix in " + curie);
        return ns + curie.substring(colon + 1);
    }

    private static String shortName(String iri, Map<String, String> prefixes) {
        String best = iri;
        for (Map.Entry<String, String> p : prefixes.entrySet()) {
            if (iri.startsWith(p.getValue()) && best.equals(iri)) best = p.getKey() + ":" + iri.substring(p.getValue().length());
        }
        return best;
    }

    private static String shortNames(Set<String> iris, Map<String, String> prefixes) {
        if (iris.isEmpty()) return "-";
        List<String> names = new ArrayList<>();
        for (String iri : iris) names.add(shortName(iri, prefixes));
        return String.join(" ", names);
    }
}
