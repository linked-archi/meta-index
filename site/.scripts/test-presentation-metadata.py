"""S01 checks for standard SHACL display annotations on the bundled example."""
from pathlib import Path
import unittest

from rdflib import Graph, Literal, Namespace, RDF, RDFS
from rdflib.namespace import SH, SKOS

ROOT = Path(__file__).resolve().parents[1]
ARCH = Namespace('https://meta.linked.archi/core#')
AM = Namespace('https://meta.linked.archi/archimate4/onto#')
EL = Namespace('https://meta.linked.archi/archimate4/element-shapes#')


class PresentationMetadata(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.elements = Graph().parse(ROOT / 'modelingLanguages/archimate/4.0/archimate4-element-shapes.ttl')
        cls.fields = {
            cls.elements.value(field, SH.path): field
            for field in cls.elements.objects(EL.ArchiMateElementShape, SH.property)
        }

    def test_default_field_sections_use_ordered_shacl_groups(self):
        for path, group, name, order in (
            (SKOS.prefLabel, EL.Overview, 'Name', 1),
            (SKOS.definition, EL.Documentation, 'Definition', 2),
        ):
            with self.subTest(field=path):
                self.assertIn((group, RDF.type, SH.PropertyGroup), self.elements)
                self.assertEqual(self.elements.value(group, RDFS.label).language, 'en')
                self.assertEqual(self.elements.value(group, SH.order).toPython(), order)
                self.assertEqual(self.elements.value(self.fields[path], SH.group), group)
                self.assertEqual(self.elements.value(self.fields[path], SH.name), Literal(name, lang='en'))
                self.assertEqual(self.elements.value(self.fields[path], SH.order).toPython(), 1)

    def test_fields_preserve_the_model_naming_policy(self):
        name = self.fields[SKOS.prefLabel]
        definition = self.fields[SKOS.definition]
        self.assertEqual(self.elements.value(name, SH.minCount).toPython(), 1)
        self.assertEqual(self.elements.value(name, SH.datatype), RDF.langString)
        self.assertIsNone(self.elements.value(definition, SH.minCount))
        self.assertIsNone(self.elements.value(definition, SH.datatype))
        targets = set(self.elements.objects(EL.ArchiMateElementShape, SH.targetClass))
        self.assertNotIn(ARCH.Element, targets)
        self.assertNotIn(AM.AndJunction, targets)


if __name__ == '__main__':
    unittest.main()
