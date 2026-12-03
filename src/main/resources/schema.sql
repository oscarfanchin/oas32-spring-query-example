create table books (
    id bigint generated always as identity primary key,
    title varchar(255) not null,
    author varchar(255) not null
);
