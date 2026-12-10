
local typedefs = require "kong.db.schema.typedefs"

return {
  name = "audience-check",
  fields = {
    { consumer = typedefs.no_consumer },
    { protocols = typedefs.protocols_http },
    {
      config = {
        type = "record",
        fields = {
          {
            expected_audience = {
              type = "string",
              required = true
            }
          }
        }
      }
    }
  }
}
