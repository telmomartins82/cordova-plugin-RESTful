## ChangeLog
#### Unreleased
- Add optional authorization and headers to get and post methods
- Add optional contentType (of the body) to post method
- Post no longer sends Content-Type: application/json by default: without contentType (or a Content-Type in headers), no Content-Type header is sent
- Fix post: body is sent as text, as received (it was parsed as a JSON array, which failed for any other body)
#### Version 0.0.4 (25.07.2017)
- Add timeout for post method
#### Version 0.0.3 (18.07.2017)
- Add Get Without Basic Authentication
- Simplified messages error
#### Version 0.0.2 
- Support platform Android