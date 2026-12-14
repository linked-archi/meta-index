package archi.docgen;

public enum AssetType {
    OWL_ONTOLOGY("OWL Ontology"),
    SHACL_SHAPES("SHACL Shapes"),
    SHACL_DERIVATION_RULES("SHACL Derivation Rules"),
    RELATIONSHIP_TABLES("Relationship Tables"),
    SKOS_TAXONOMY("SKOS Taxonomy"),
    VIEWPOINT_DEFINITIONS("Viewpoint Definitions"),
    METAMODEL_MANIFEST("Metamodel Manifest"),
    DELIVERABLE_TEMPLATES("Deliverable Templates"),
    QUESTION_SET("Question Set"),
    REFERENCE_DATA("Reference Data"),
    PRESENTATION_CONTEXTS("Presentation Contexts"),
    VISUAL_NOTATION("Visual Notation"),
    MODEL("Model"),
    UNKNOWN("Unknown");

    private final String label;

    AssetType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
