## ChangeLog
#### Unreleased
- Add optional authorization and headers to get and post methods
- Add optional timeout to get method
- Add optional contentType (of the body) to post method
- Post no longer sends Content-Type: application/json by default: without contentType (or a Content-Type in headers), no Content-Type header is sent
- Fix crash of the app when get fails with no response (no network, host not reachable, timeout)
- Fix crash on empty responses (e.g. 204) in all methods
- Fix get never calling back when the response is not JSON or the error body is a JSON array
- Timeout is now per request (it used to leak from post into later calls); default 10 seconds
- No automatic retries anymore (it was up to 5): failures go straight to the error callback and a post is never sent twice
- Credentials no longer leak between calls (basic auth is only sent when user or pass is given)
- isReachable runs in the background with a 10 seconds timeout
- Fix post: body is sent as text, as received (it was parsed as a JSON array, which failed for any other body)
#### Version 0.0.4 (25.07.2017)
- Add timeout for post method
#### Version 0.0.3 (18.07.2017)
- Add Get Without Basic Authentication
- Simplified messages error
#### Version 0.0.2 
- Support platform Android