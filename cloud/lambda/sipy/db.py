"""Thin wrapper over the RDS Data API, so repositories only deal with SQL and dicts."""
import json


class DataApi:
    def __init__(self, client, cluster_arn, secret_arn, database):
        self._client = client
        self._cluster_arn = cluster_arn
        self._secret_arn = secret_arn
        self._database = database

    def query(self, sql, **params):
        """Runs a statement and returns its rows (also works for INSERT ... RETURNING)."""
        response = self._run(sql, params, formatRecordsAs="JSON")
        return json.loads(response.get("formattedRecords") or "[]")

    def query_one(self, sql, **params):
        rows = self.query(sql, **params)
        return rows[0] if rows else None

    def execute(self, sql, **params):
        """Runs a statement and returns how many rows it changed."""
        return self._run(sql, params).get("numberOfRecordsUpdated", 0)

    def _run(self, sql, params, **extra):
        return self._client.execute_statement(
            resourceArn=self._cluster_arn,
            secretArn=self._secret_arn,
            database=self._database,
            sql=sql,
            parameters=[_to_parameter(name, value) for name, value in params.items()],
            **extra,
        )


def _to_parameter(name, value):
    # bool must be checked before int: in Python, True is also an int.
    if value is None:
        field = {"isNull": True}
    elif isinstance(value, bool):
        field = {"booleanValue": value}
    elif isinstance(value, int):
        field = {"longValue": value}
    elif isinstance(value, float):
        field = {"doubleValue": value}
    else:
        field = {"stringValue": str(value)}
    return {"name": name, "value": field}
