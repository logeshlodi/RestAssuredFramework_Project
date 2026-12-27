#!/usr/bin/env bash
# Temporary: checks which public practice APIs answer from GitHub Actions.
p() { echo "=== $*"; curl -sS -m 25 -i "$@" 2>&1 | grep -iv '^\(set-cookie\|date\|server\|nel\|report-to\|cf-\|alt-svc\|via\|x-envoy\)' | head -c 1500; echo; }
S='<?xml version="1.0" encoding="utf-8"?><soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"><soap:Body><NumberToWords xmlns="http://www.dataaccess.com/webservicesserver/"><ubiNum>42</ubiNum></NumberToWords></soap:Body></soap:Envelope>'
p --http1.1 -X POST -H 'Content-Type: text/xml; charset=utf-8' -H 'SOAPAction: ""' -d "$S" https://www.dataaccess.com/webservicesserver/NumberConversion.wso
p --http1.1 -X POST -H 'Content-Type: text/xml; charset=utf-8' -d "${S/42/abc}" https://www.dataaccess.com/webservicesserver/NumberConversion.wso
p --http1.1 -X POST -H 'Content-Type: text/xml; charset=utf-8' -H 'SOAPAction: "http://tempuri.org/Add"' -d '<?xml version="1.0" encoding="utf-8"?><soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"><soap:Body><Add xmlns="http://tempuri.org/"><intA>2</intA><intB>3</intB></Add></soap:Body></soap:Envelope>' http://www.dneonline.com/calculator.asmx
p https://self-signed.badssl.com/
p -k https://self-signed.badssl.com/
p https://expired.badssl.com/
E=$(curl -sS -D - -o /dev/null https://jsonplaceholder.typicode.com/posts/1 | grep -i '^etag' | cut -d' ' -f2 | tr -d '\r')
echo "etag=$E"
p -H "If-None-Match: $E" https://jsonplaceholder.typicode.com/posts/1
p "https://pokeapi.co/api/v2/pokemon-color?limit=4"
p "https://pokeapi.co/api/v2/pokemon-color?offset=8&limit=4"
p -o /dev/null -w '%{content_type} %{size_download}\n' https://httpbin.org/image/png
p https://httpbin.org/robots.txt
p -F 'metadata=@.github/CODEOWNERS;type=application/json' -F 'file=@src/test/resources/testdata/users.csv;type=text/csv' https://postman-echo.com/post
p -H 'X-Correlation-Id: ra-1' https://postman-echo.com/headers
p https://postman-echo.com/delay/3 -m 10
p https://demo.duendesoftware.com/.well-known/openid-configuration/jwks
TOK=$(curl -sS -d 'grant_type=client_credentials&client_id=m2m&client_secret=secret' https://demo.duendesoftware.com/connect/token)
echo "$TOK" | sed 's/"access_token":"[^"]*"/"access_token":"<hidden>"/'
echo "$TOK" | sed -n 's/.*"access_token":"\([^".]*\)\.\([^".]*\)\..*/\1 \2/p' | while read h b; do echo "$h" | base64 -d 2>/dev/null; echo; echo "$b==" | tr '_-' '/+' | base64 -d 2>/dev/null; echo; done
p -H 'Content-Type: application/json' -X POST -d '{"query":"query($code: ID!){ country(code: $code){ name capital currency languages { code name } } }","variables":{"code":"ZZ"}}' https://countries.trevorblades.com/
p -H 'Content-Type: application/json' -X POST -d '{"query":"{ countryy }"}' https://countries.trevorblades.com/
p -H 'Accept: application/json' https://restful-booker.herokuapp.com/booking/999999
p -H 'Accept: application/json' "https://restful-booker.herokuapp.com/booking?checkin=2014-03-13"
