# Dropbox OAuth Integration Service

A Spring Boot service for integrating with Dropbox Business API using OAuth 2.0 authentication flow. This service handles team authentication and provides access to Dropbox team information.

## Features

- OAuth 2.0 authorization code flow
- Automatic token exchange
- Token refresh capability
- Team information retrieval

## Prerequisites

- Java 11 or higher
- Spring Boot 2.x+
- Maven or Gradle
- Dropbox Business account
- Dropbox App with team permissions

## Configuration

### 1. Dropbox App Setup

1. Go to [Dropbox App Console](https://www.dropbox.com/developers/apps)
2. Create a new app
3. Select "Scoped access"
4. Choose "Team" as the access type
5. Add required permissions:
  - `team_info.read`
  - `members.read`
6. Set redirect URI: `https://localhost:8080/dropbox/callback`

### 2. Application Configuration

Add to `application.properties`:

```properties
# Dropbox Configuration
dropbox.client.id=your_client_id_here
dropbox.client.secret=your_client_secret_here
dropbox.redirect.uri=http://localhost:8080


```

## Usage


### 1. Authentication Flow

#### Step 1: Start Authentication
```http
GET http://localhost:8080/api/auth-url
```
This redirects the user to Dropbox authorization page.

#### Step 2: User Authorization
User visits the authorization URL from Step 1, grants permission on Dropbox website, and gets an authorization code from the redirect.

```http
POST http://localhost:8080/api/authenticate?code=auth_code 
```
Exchange the authorization code for access token.

#### Step 3: Get Team Information
```http
GET http://localhost:8080/api/team-info         
```
Returns team information after successful authentication.

### 2. Manual Code Usage

If you have an authorization code manually:

```bash
curl --location 'https://api.dropbox.com/oauth2/token' \
--header 'Content-Type: application/x-www-form-urlencoded' \
--data-urlencode 'code=YOUR_AUTH_CODE_HERE' \
--data-urlencode 'grant_type=authorization_code' \
--data-urlencode 'client_id=your_client_id' \
--data-urlencode 'client_secret=your_client_secret' \
--data-urlencode 'redirect_uri=https://localhost:8080/dropbox/callback'
```

## API Endpoints

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/auth-url` | GET    | Start OAuth flow - redirects to Dropbox |
| `/api/authenticate` | POST   | Exchange auth code for token |
| `/api/team-info` | GET    | Get team information |



## Example Response

Successful team info response:
```json
{
  "name": "Your Team Name",
  "team_id": "dbtid:xxxxxxxx",
  "num_licensed_users": 10,
  "num_provisioned_users": 8,
  "policies": {
    "sharing": {
      "shared_folder_member_policy": "team",
      "shared_folder_join_policy": "from_anyone"
    }
  }
}
```