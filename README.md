
# Cordova Plugin RESTful 
Cordova plugin RESTful helps you to use http request with basic authentication
* [Instalation](#instalation)
* [Supported platforms](#supported-platforms)
* [How to use](#how-to-use)
* [Full example Ionic2 / Angular2](#full-example-ionic2-angular2)

# Instalation
## Cordova CLI
Open terminal

```shell
cordova plugin add cordova-plugin-restful --save
```
## NPM
Open terminal
```shell
npm install cordova-plugin-restful
```

# Supported platforms
* Android 

# How to use
Every call ends in exactly one call to the success or the error callback, also when there is no network,
the host can't be reached or the request times out (status code `0` in the error message).
Requests are not retried automatically.

The timeout (default 10 seconds) is used both to connect and while waiting for data; values under 1000 ms also use 10 seconds.
## Get
### Basic authenticaton (User & Password)
```javascript
cordova.plugins.RESTful.get(user, pass, url, (resp) => {
        console.log('Success call get');
    }, (err) => {
        // Handle error
        console.error(err)
    });
```
### With Authorization, headers and timeout (optional)
`get(user, pass, url, [authorization], [headers], [timeout], success, error)`

* `authorization`: value of the `Authorization` header (e.g. `'Bearer xyz'`); when given, it is used instead of basic auth with user/pass.
* `timeout`: in milliseconds; left out, `0` or `null` uses the default of 10 seconds.
* Optional arguments can be left out from the end, or passed as `null`.
```javascript
var headers = { 'Accept': 'application/json', 'X-Api-Key': 'abc' };
cordova.plugins.RESTful.get(null, null, url, 'Bearer ' + token, headers, 15000, (resp) => {
        console.log('Success call get');
    }, (err) => {
        console.error(err)
    });
```
### Without basic authenticaton
```javascript
cordova.plugins.RESTful.getSimple(url, (resp) => {
        console.log('Success call get');
    }, (err) => {
        // Handle error
        console.error(err)
    });
```
## Post

```javascript
cordova.plugins.RESTful.post(user, pass, url, body, timeout, (resp) => {
        console.log('Success send post');
    }, (err) => {
        // Handle error
        console.error(err)
    });
```
`body` is a string and is sent exactly as given (e.g. `JSON.stringify(obj)`).
`timeout` is in milliseconds; left out, `0` or `null` uses the default of 10 seconds.
No `Content-Type` is sent unless you give one (see below); for JSON, pass `'application/json'`.

### With Content-Type, Authorization and headers (optional)
`post(user, pass, url, body, timeout, [contentType], [authorization], [headers], success, error)`

* `contentType`: Content-Type of the body. If left out, `null` or empty, the `Content-Type` in `headers` is used; if there is none, no `Content-Type` header is sent.
* `authorization`: value of the `Authorization` header (e.g. `'Bearer xyz'`); when given, it is used instead of basic auth with user/pass.
* Optional arguments can be left out from the end, or passed as `null`.
```javascript
var headers = { 'X-Api-Key': 'abc' };
cordova.plugins.RESTful.post(null, null, url, body, timeout, 'text/plain', 'Bearer ' + token, headers, (resp) => {
        console.log('Success send post');
    }, (err) => {
        console.error(err)
    });
```
# Full example Ionic2 / Angular2

```javascript

import { Component } from '@angular/core';
import { NavController, NavParams } from 'ionic-angular';

declare var cordova: any

@Component({
  selector: 'page-rest',
  templateUrl: 'rest.html'
})
export class RestPage {

  private user: string = 'yourUser';
  private pass: string = 'yourPass';
  private url : string = 'http://example.com/rest';

  constructor(public navCtrl: NavController, public navParams: NavParams)
  { }

  get() {
    cordova.plugins.RESTful.get(this.user, this.pass, this.url, (resp) => {
        console.log('Success call get');
    }, (err) => {
        // Handle error
        console.error(err)
    });
  }

}

```