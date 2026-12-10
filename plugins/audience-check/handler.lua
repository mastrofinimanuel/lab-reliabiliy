
local cjson = require "cjson.safe"

local AudienceCheck = {
  VERSION = "1.0.0",
  -- Il JWT plugin ha priorità 1450.
  -- Questo plugin deve girare dopo.
  PRIORITY = 1000,
}

local function decode_payload(token)
  local parts = {}
  for part in token:gmatch("[^.]+") do
    parts[#parts + 1] = part
  end

  if #parts ~= 3 then
    return nil
  end

  local payload = parts[2]
    :gsub("-", "+")
    :gsub("_", "/")

  local remainder = #payload % 4
  if remainder == 2 then
    payload = payload .. "=="
  elseif remainder == 3 then
    payload = payload .. "="
  elseif remainder ~= 0 then
    return nil
  end

  local decoded = ngx.decode_base64(payload)
  if not decoded then
    return nil
  end

  return cjson.decode(decoded)
end

function AudienceCheck:access(conf)
  kong.log.warn("[AUDIENCE-CHECK] ENTERED access phase")
  local authorization = kong.request.get_header("Authorization")

  if not authorization then
    return kong.response.exit(401, {
      message = "Missing Authorization header"
    })
  end

  local token = authorization:match("^[Bb]earer%s+(.+)$")

  if not token then
    return kong.response.exit(401, {
      message = "Missing Bearer token"
    })
  end

  -- La verifica crittografica deve essere già stata
  -- effettuata dal plugin JWT nativo di Kong.
  local claims = decode_payload(token)

  if not claims then
    return kong.response.exit(401, {
      message = "Invalid JWT payload"
    })
  end

  local aud = claims.aud
  local valid = false

  if type(aud) == "string" then
    valid = aud == conf.expected_audience

  elseif type(aud) == "table" then
    for _, value in ipairs(aud) do
      if value == conf.expected_audience then
        valid = true
        break
      end
    end
  end

  if not valid then
    kong.log.warn(
      "Audience rejected. Expected: ",
      conf.expected_audience
    )

    return kong.response.exit(401, {
      message = "Invalid token audience"
    })
  end
end

return AudienceCheck
