ID_PATTERN = /^[A-Za-z][A-Za-z0-9._-]{0,79}$/

normalizeAssetPath = (value) ->
  if typeof value isnt 'string' or value.length is 0 or value.indexOf('\\') isnt -1
    throw new TypeError 'Asset path must be a non-empty relative POSIX path'

  segments = value.split '/'
  if value[0] is '/' or segments.some((segment) -> segment is '' or segment is '.' or segment is '..')
    throw new TypeError 'Asset path must not be absolute or contain empty, dot, or parent segments'

  segments.join '/'

createCatalog = (assets) ->
  unless Array.isArray assets
    throw new TypeError 'Assets must be an array'

  ids = new Set()
  paths = new Set()
  normalized = assets.map (asset) ->
    unless asset? and typeof asset is 'object'
      throw new TypeError 'Each asset must be an object'
    unless typeof asset.id is 'string' and ID_PATTERN.test asset.id
      throw new TypeError 'Asset id must contain 1-80 safe identifier characters'

    path = normalizeAssetPath asset.path
    if ids.has asset.id
      throw new TypeError "Duplicate asset id: #{asset.id}"
    if paths.has path
      throw new TypeError "Duplicate asset path: #{path}"
    ids.add asset.id
    paths.add path

    record =
      id: asset.id
      path: path
    if asset.mimeType?
      unless typeof asset.mimeType is 'string' and asset.mimeType.length > 0
        throw new TypeError 'Asset MIME type must be a non-empty string'
      record.mimeType = asset.mimeType
    if asset.sha256?
      unless typeof asset.sha256 is 'string' and /^[a-fA-F0-9]{64}$/.test asset.sha256
        throw new TypeError 'Asset SHA-256 must contain exactly 64 hexadecimal characters'
      record.sha256 = asset.sha256.toLowerCase()
    Object.freeze record

  Object.freeze normalized

module.exports = { createCatalog, normalizeAssetPath }
