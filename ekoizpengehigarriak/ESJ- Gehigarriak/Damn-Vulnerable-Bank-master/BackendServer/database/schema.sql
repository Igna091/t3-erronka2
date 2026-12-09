create table users (
  id integer PRIMARY KEY auto_increment,
  username varchar(100) UNIQUE NOT NULL,
  password varchar(1024) NOT NULL,
  account_number integer UNIQUE NOT NULL,
  balance integer default 0 NOT NULL CHECK (balance >= 0),
  is_admin boolean NOT NULL default false
) engine = innodb;

create table transactions (
  id integer PRIMARY KEY auto_increment,
  from_account int(11) NOT NULL,
  to_account int(11) NOT NULL,
  amount int NOT NULL CHECK (amount > 0)
) engine = innodb;

create table beneficiaries (
  id integer PRIMARY KEY auto_increment,
  account_number int(11) NOT NULL,
  beneficiary_account_number int(11) NOT NULL,
  approved boolean default false NOT NULL,
  UNIQUE (account_number, beneficiary_account_number)
) engine = innodb;

REVOKE ALL PRIVILEGES ON dvba.* FROM 'dvba_app'@'%';
GRANT SELECT, INSERT, UPDATE, DELETE ON dvba.* TO 'dvba_app'@'%';
