## ChangeLog
#### Unreleased
- Add optional authorization and headers to get and post methods
- Add optional contentType (of the body) to post method
- Fix post: body is sent as text, as received (it was parsed as a JSON array, which failed for any other body)
#### Version 0.0.4 (25.07.2017)
- Add timeout for post method
#### Version 0.0.3 (18.07.2017)
- Add Get Without Basic Authentication
- Simplified messages error
#### Version 0.0.2 
- Support platform Android