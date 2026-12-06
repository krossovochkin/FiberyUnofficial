<a href="https://github.com/krossovochkin/FiberyUnofficial/actions?query=workflow%3Apipeline" target="_blank">![](https://github.com/krossovochkin/FiberyUnofficial/workflows/pipeline/badge.svg)</a> <a href="https://github.com/krossovochkin/FiberyUnofficial/actions?query=workflow%3Apipeline" target="_blank">![Coverage](https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/krossovochkin/FiberyUnofficial/badges/coverage.json)</a> <a href="https://github.com/krossovochkin/FiberyUnofficial/releases" target="_blank">![GitHub tag (latest SemVer pre-release)](https://img.shields.io/github/v/tag/krossovochkin/FiberyUnofficial?color=yellow&include_prereleases&label=version&sort=semver)</a>

# Fibery Unofficial
Android companion application for [Fibery](https://fibery.io).<br>
Fibery is a work management platform that adapts to companies and grows with them.

## Features

### Login

### Application List

### Entity Type List
  - per application

### Entity List
  - per entity type
  - for particular entity (child entities)
  - pagination support
  - filter by single select fields
  - sort
  - create entity
  - add entity relation (pick or create on inner Entity List)
  - remove entity relation (on inner Entity List)
    
### Entity Details
  - Entity name (read-only)
  - Delete entity
  - Description (markdown, read-only)
  - Rich Text field (markdown, read-only)
  - Text fields (read-only)
  - URL fields (read-only, openable)
  - Email fields (read-only, openable)
  - Number fields (read-only, int, decimal, unit support, precision support)
  - Checkbox fields (read-only)
  - Date-Time fields (read-only, date, date-time, date-range, date-time-range support)
  - Single select fields (update supported)
  - Multi select fields (update supported)
  - One-to-one relation fields (update supported)
  - One-to-many relation fields (update supported)
  - Many-to-many relation fields (update supported)
  
### Entity Picker

  - search
  - create entity by name

### Create Entity
  - Entity name
  
### Extensions

  - Workflow (single-select like)
  - Assignments (many-to-many relation with User entity like)
  - Files (list, download)
  - Comments (read-only)

### Miscellaneous

  - Dark Theme support
  - Material Design Transitions
  - Edge-to-Edge support

## Missing Features
- Views
    - Table
    - Board
    - Timeline
    - Whiteboard
    - Chart
    - etc.
- Extensions
    - Avatar
    - etc.

## Login
In order to login one need do the following steps:
- Open app
- Enter account name (`<account>` in `<account>.fibery.io`)
- Enter [API token](https://developers.fibery.com/guides/getting-started/authentication.md)
- Click "Sign in"
- Profit

## Development
[Fibery API](https://developers.fibery.com/guides/http-api/overview.md)

# License

Copyright 2020 Vasya Drobushkov

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

   http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.

Fibery ©
