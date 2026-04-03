create table if not exists students (
    id serial primary key,
    name varchar(255) not null,
    email varchar(255) not null unique,
    grade int not null
);