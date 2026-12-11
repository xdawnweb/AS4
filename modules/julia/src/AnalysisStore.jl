struct AnalysisStore
    database::SQLite.DB
end

function open_analysis_store(path::AbstractString)
    if path != ":memory:"
        mkpath(dirname(abspath(path)))
    end
    database = SQLite.DB(path)
    DBInterface.execute(database, """
        CREATE TABLE IF NOT EXISTS analysis_runs (
            id INTEGER PRIMARY KEY,
            created_at TEXT NOT NULL,
            kind TEXT NOT NULL,
            backend TEXT NOT NULL,
            input_json TEXT NOT NULL,
            result_json TEXT NOT NULL
        )
    """)
    return AnalysisStore(database)
end

function record_analysis!(
    store::AnalysisStore,
    kind::AbstractString,
    backend::AbstractString,
    input,
    result,
)
    DBInterface.execute(
        store.database,
        """
        INSERT INTO analysis_runs (created_at, kind, backend, input_json, result_json)
        VALUES (?, ?, ?, ?, ?)
        """,
        (string(now(UTC)), kind, backend, JSON.json(input), JSON.json(result)),
    )
    row = first(DBInterface.execute(store.database, "SELECT last_insert_rowid() AS id"))
    return Int(row.id)
end

function close_analysis_store(store::AnalysisStore)
    close(store.database)
end
