import unittest

from sipy.db import DataApi


class FakeRdsData:
    def __init__(self):
        self.calls = []

    def execute_statement(self, **kwargs):
        self.calls.append(kwargs)
        return {"formattedRecords": '[{"id": 7}]', "numberOfRecordsUpdated": 1}


class DataApiTest(unittest.TestCase):
    def test_parameters_get_data_api_types(self):
        client = FakeRdsData()
        DataApi(client, "cluster", "secret", "sipy").query(
            "SELECT 1", flag=True, count=3, ratio=0.5, text="hi", nothing=None)
        params = {p["name"]: p["value"] for p in client.calls[0]["parameters"]}
        self.assertEqual(params["flag"], {"booleanValue": True})
        self.assertEqual(params["count"], {"longValue": 3})
        self.assertEqual(params["ratio"], {"doubleValue": 0.5})
        self.assertEqual(params["text"], {"stringValue": "hi"})
        self.assertEqual(params["nothing"], {"isNull": True})

    def test_query_one_returns_first_row(self):
        self.assertEqual(DataApi(FakeRdsData(), "c", "s", "d").query_one("SELECT 1"), {"id": 7})


if __name__ == "__main__":
    unittest.main()
