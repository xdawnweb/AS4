using AS4Numerics

port = parse(Int, get(ENV, "AS4_JULIA_PORT", "8765"))
host = get(ENV, "AS4_JULIA_HOST", "127.0.0.1")
database_path = get(ENV, "AS4_DB_PATH", joinpath(homedir(), ".as4", "analysis.sqlite3"))

println("AS4 Julia service listening on http://", host, ":", port)
println("Analysis database: ", database_path)
start_service(; host, port, database_path)
