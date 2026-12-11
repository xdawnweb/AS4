severities = <[ error warning info ]>

create-diagnostic = (diagnostic) ->
  unless diagnostic? and typeof diagnostic is 'object'
    throw new TypeError 'Diagnostic must be an object'
  { severity, message, file, line, column } = diagnostic
  unless severities.includes severity
    throw new TypeError "Unsupported diagnostic severity: #{severity}"
  unless typeof message is 'string' and message.trim().length > 0
    throw new TypeError 'Diagnostic message must not be empty'
  unless typeof file is 'string' and file.length > 0
    throw new TypeError 'Diagnostic file must not be empty'
  unless Number.isInteger(line) and line > 0 and Number.isInteger(column) and column > 0
    throw new TypeError 'Diagnostic line and column must be positive integers'
  Object.freeze { severity, message, file, line, column }

format-diagnostic = (input) ->
  diagnostic = create-diagnostic input
  "#{diagnostic.file}:#{diagnostic.line}:#{diagnostic.column}: #{diagnostic.severity}: #{diagnostic.message}"

format-diagnostics = (diagnostics) ->
  unless Array.isArray diagnostics
    throw new TypeError 'Diagnostics must be an array'
  diagnostics.map(format-diagnostic).join '\n'

module.exports =
  createDiagnostic: create-diagnostic
  formatDiagnostic: format-diagnostic
  formatDiagnostics: format-diagnostics
