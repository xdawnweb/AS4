SOURCE_EXTENSIONS = new Set ['.as', '.as4']

normalizeSourcePath = (value) ->
  unless typeof value is 'string' and value.length > 0 and value.indexOf('\\') is -1
    throw new TypeError 'Source path must be a non-empty relative POSIX path'

  segments = value.split '/'
  if value[0] is '/' or segments.some((segment) -> segment is '' or segment is '.' or segment is '..')
    throw new TypeError 'Source path must not be absolute or contain empty, dot, or parent segments'

  extension = value.slice value.lastIndexOf '.'
  unless SOURCE_EXTENSIONS.has extension.toLowerCase()
    throw new TypeError "Unsupported ActionScript source extension: #{extension}"
  value

createSourceIndex = (paths) ->
  unless Array.isArray paths
    throw new TypeError 'Source paths must be an array'

  seen = new Set()
  entries = paths.map (value) ->
    path = normalizeSourcePath value
    key = path.toLowerCase()
    if seen.has key
      throw new TypeError "Duplicate source path: #{path}"
    seen.add key
    extension = path.slice path.lastIndexOf '.'
    Object.freeze { path, format: extension.slice(1).toLowerCase() }

  Object.freeze entries.sort (left, right) -> left.path.localeCompare right.path

module.exports = { createSourceIndex, normalizeSourcePath }
