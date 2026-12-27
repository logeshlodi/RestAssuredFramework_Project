#!/usr/bin/env bash
# Temporary: checks which public practice APIs answer from GitHub Actions.
p() { echo "=== $*"; curl -sS -m 25 -i "$@" | head -c 900; echo; }
J=https://jsonplaceholder.typicode.com
p $J/posts/1
p -X OPTIONS $J/posts
p -I $J/users/1
p -X PATCH -H 'Content-Type: application/json' -d '{"title":"x"}' $J/posts/1
p -X POST --data-urlencode 'username=learner' $J/posts
p $J/does-not-exist
p -X POST -H 'Content-Type: application/json' -d '{"id":"42","name":"N","address":{"line1":"a","city":"Chennai","country":"India"},"roles":["r","t"]}' $J/users
p "$J/users?username=Bret"
R=https://restful-booker.herokuapp.com
p $R/ping
p -H 'Accept: application/xml' $R/booking/1
p "$R/booking?firstname=Sally"
p -X POST -H 'Accept: application/json' -H 'Content-Type: application/x-www-form-urlencoded' -d 'firstname=Jim&lastname=Brown&totalprice=111&depositpaid=true&bookingdates%5Bcheckin%5D=2027-01-01&bookingdates%5Bcheckout%5D=2027-01-02&additionalneeds=Breakfast' $R/booking
p -X POST -H 'Accept: application/json' -H 'Content-Type: application/json' -d '{"username":"admin","password":"wrong"}' $R/auth
p -X PATCH -H 'Accept: application/json' -H 'Content-Type: application/json' -u admin:password123 -d '{"firstname":"P"}' $R/booking/1
p -X DELETE $R/booking/1
E=https://postman-echo.com
p -u postman:password $E/basic-auth
p -u postman:wrong $E/basic-auth
p -H 'Authorization: Bearer demo-token' -H 'X-API-Key: demo' $E/headers
p "$E/cookies/set?sessionId=demo-session"
p -b 'sessionId=demo-session' $E/cookies
p "$E/get?status=active&page=2&limit=10"
p $E/status/422
p -F 'file=@pom.xml;type=text/plain' $E/post
p -d 'username=learner&password=x' $E/post
p -m 5 $E/delay/1
p "$E/response-headers?X-API-Version=1"
H=https://httpbin.org
p -H 'Authorization: Bearer demo-token' $H/bearer
p $H/bearer
p $H/xml
p $H/status/503
D=https://demo.duendesoftware.com
p -d 'grant_type=client_credentials&client_id=m2m&client_secret=secret' $D/connect/token
p -d 'grant_type=client_credentials&client_id=m2m&client_secret=wrong' $D/connect/token
p $D/api/test
p $D/.well-known/openid-configuration
TOK=$(curl -sS -d 'grant_type=client_credentials&client_id=m2m&client_secret=secret' $D/connect/token | sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p')
p -H "Authorization: Bearer $TOK" $D/api/test
p -X POST -H 'Content-Type: application/json' -d '{"query":"{ country(code: \"IN\") { name capital currency } }"}' https://countries.trevorblades.com/
p -X POST -H 'Content-Type: application/json' -d '{"query":"query($id: ID!){ user(id: $id){ id name } }","variables":{"id":"1"}}' https://graphqlzero.almansi.me/api
p -X POST -H 'Content-Type: text/xml; charset=utf-8' -d '<?xml version="1.0" encoding="utf-8"?><soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"><soap:Body><NumberToWords xmlns="http://www.dataaccess.com/webservicesserver/"><ubiNum>42</ubiNum></NumberToWords></soap:Body></soap:Envelope>' https://www.dataaccess.com/webservicesserver/NumberConversion.wso
p https://pokeapi.co/api/v2/pokemon/1 
p "https://petstore.swagger.io/v2/pet/findByStatus?status=sold"
p -H 'Accept: application/xml' https://petstore.swagger.io/v2/pet/1
p https://reqres.in/api/users/2
p https://www.selenium.dev/selenium/web/icon.png
p -I https://the-internet.herokuapp.com/download/some-file.txt
p https://the-internet.herokuapp.com/download
